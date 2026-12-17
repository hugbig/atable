package fr.atable.menus.ui

import fr.atable.menus.data.ImportError
import fr.atable.menus.data.MAX_IMPORT_BYTES
import fr.atable.menus.data.MenuRepository
import fr.atable.menus.data.MenuStore
import fr.atable.menus.data.ParseResult
import fr.atable.menus.data.parseMenu
import fr.atable.menus.ui.importing.ImportFailure
import fr.atable.menus.ui.importing.ImportState
import fr.atable.menus.ui.importing.ImportViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.IOException
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ImportViewModelTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val dispatcher = UnconfinedTestDispatcher()
    private val example = javaClass.getResource("/menu-example.json")!!.readText()
    private val menuA = (parseMenu(example) as ParseResult.Success).menu.copy(title = "A")
    private val textB = example.replace("Semaine d'exemple", "B")
    private val now = Instant.parse("2026-12-17T10:00:00Z")
    private var changes = 0

    private lateinit var repository: MenuRepository
    private lateinit var viewModel: ImportViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        MenuStore(folder.root).save(menuA, now.minusSeconds(3600))
        repository = MenuRepository(MenuStore(folder.root), clock = { now }, onChanged = { changes++ })
        repository.load()
        viewModel = ImportViewModel(repository, dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun activeTitle() = MenuStore(folder.root).load()?.menu?.title

    @Test
    fun `a valid menu waits for review and does not replace the active one`() {
        viewModel.receiveText(textB)
        val review = viewModel.state.value as ImportState.Review
        assertEquals("B", review.menu.title)
        assertEquals("A", activeTitle())
        assertEquals(0, changes)
    }

    @Test
    fun `confirming replaces the active menu once and stamps the import time`() {
        viewModel.receiveText(textB)
        viewModel.confirm(viewModel.state.value as ImportState.Review)
        assertEquals(ImportState.Idle, viewModel.state.value)
        assertEquals("B", activeTitle())
        assertEquals("B", repository.menu.value!!.menu.title)
        assertEquals(now, repository.menu.value!!.importedAt)
        assertEquals(1, changes)
    }

    @Test
    fun `cancelling keeps the active menu`() {
        viewModel.receiveText(textB)
        viewModel.cancel()
        assertEquals(ImportState.Idle, viewModel.state.value)
        assertEquals("A", activeTitle())
        assertEquals(0, changes)
    }

    @Test
    fun `confirming with nothing to review does nothing`() {
        viewModel.confirm(ImportState.Review(menuA, emptyList()))
        assertEquals(ImportState.Idle, viewModel.state.value)
        assertEquals("A", activeTitle())
        assertEquals(0, changes)
    }

    @Test
    fun `an invalid menu gives its reason and keeps the active menu`() {
        viewModel.receiveText("pas un menu")
        assertEquals(ImportState.Error(ImportFailure.Invalid(ImportError.NotAMenu)), viewModel.state.value)
        assertEquals("A", activeTitle())
    }

    @Test
    fun `warnings are passed on to the review`() {
        viewModel.receiveText(textB.replace("\"recipeId\": \"fondue\"", "\"recipeId\": \"absente\""))
        assertEquals(1, (viewModel.state.value as ImportState.Review).warnings.size)
    }

    @Test
    fun `an empty or missing text is reported as empty`() {
        listOf(null, "", "  \n").forEach {
            viewModel.receiveText(it)
            assertEquals(ImportState.Error(ImportFailure.Empty), viewModel.state.value)
        }
    }

    @Test
    fun `a shared file is read and reviewed`() {
        viewModel.receiveStream { ByteArrayInputStream(textB.toByteArray()) }
        assertEquals("B", (viewModel.state.value as ImportState.Review).menu.title)
    }

    @Test
    fun `a file over the size limit is refused as too large`() {
        viewModel.receiveStream { ByteArrayInputStream(ByteArray(MAX_IMPORT_BYTES + 1) { ' '.code.toByte() }) }
        assertEquals(ImportState.Error(ImportFailure.Invalid(ImportError.TooLarge)), viewModel.state.value)
    }

    @Test
    fun `a file that is not a menu, like a Word document, is refused`() {
        val docx = byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00, 0x7B, 0x08, 0x7D) + ByteArray(2000) { (it * 31).toByte() }
        viewModel.receiveStream { ByteArrayInputStream(docx) }
        assertEquals(ImportState.Error(ImportFailure.Invalid(ImportError.NotAMenu)), viewModel.state.value)
        assertEquals("A", activeTitle())
    }

    @Test
    fun `a file that cannot be opened is reported as unreadable`() {
        viewModel.receiveStream { null }
        assertEquals(ImportState.Error(ImportFailure.Unreadable), viewModel.state.value)
        viewModel.receiveStream { throw SecurityException("no access") }
        assertEquals(ImportState.Error(ImportFailure.Unreadable), viewModel.state.value)
        viewModel.receiveStream { throw IOException("gone") }
        assertEquals(ImportState.Error(ImportFailure.Unreadable), viewModel.state.value)
    }

    @Test
    fun `a failed save is reported and keeps the active menu`() {
        viewModel.receiveText(textB)
        assumeTrue(folder.root.setWritable(false) && !folder.root.canWrite())
        try {
            viewModel.confirm(viewModel.state.value as ImportState.Review)
            assertEquals(ImportState.Error(ImportFailure.SaveFailed), viewModel.state.value)
            assertEquals("A", activeTitle())
            assertEquals(0, changes)
        } finally {
            folder.root.setWritable(true)
        }
    }

    @Test
    fun `deleting the menu empties the repository and notifies once`() {
        repository.delete()
        assertNull(repository.menu.value)
        assertNull(activeTitle())
        assertEquals(1, changes)
        assertTrue(repository.loaded.value)
    }

    @Test
    fun `a source that fails in an unexpected way is reported as unreadable`() {
        for (failure in listOf(IllegalStateException("provider died"), UnsupportedOperationException(), NullPointerException())) {
            viewModel.receiveStream { throw failure }
            assertEquals(ImportState.Error(ImportFailure.Unreadable), viewModel.state.value)
        }
    }

    @Test
    fun `a read that ends after Cancel does not bring the review back`() {
        val slow = StandardTestDispatcher(dispatcher.scheduler)
        val slowViewModel = ImportViewModel(repository, slow)
        slowViewModel.receiveText(textB)
        assertEquals(ImportState.Reading, slowViewModel.state.value)
        slowViewModel.cancel()
        slow.scheduler.advanceUntilIdle()
        assertEquals(ImportState.Idle, slowViewModel.state.value)
    }

    @Test
    fun `only the latest of two imports reaches the review`() {
        val slow = StandardTestDispatcher(dispatcher.scheduler)
        val slowViewModel = ImportViewModel(repository, slow)
        slowViewModel.receiveText(textB)
        slowViewModel.receiveText("hello")
        slow.scheduler.advanceUntilIdle()
        assertEquals(ImportState.Error(ImportFailure.Invalid(ImportError.NotAMenu)), slowViewModel.state.value)
    }

    @Test
    fun `confirming a review that is no longer on screen saves nothing`() {
        viewModel.receiveText(textB)
        val shown = viewModel.state.value as ImportState.Review
        viewModel.receiveText(example.replace("Semaine d'exemple", "C"))
        viewModel.confirm(shown)
        assertEquals("A", activeTitle())
        assertEquals("C", (viewModel.state.value as ImportState.Review).menu.title)
        assertEquals(0, changes)
    }

    @Test
    fun `a second tap while the menu is being saved saves it only once`() {
        val slow = StandardTestDispatcher(dispatcher.scheduler)
        val slowViewModel = ImportViewModel(repository, slow)
        slowViewModel.receiveText(textB)
        slow.scheduler.advanceUntilIdle()
        val shown = slowViewModel.state.value as ImportState.Review
        slowViewModel.confirm(shown)
        slowViewModel.confirm(shown)
        slow.scheduler.advanceUntilIdle()
        assertEquals(ImportState.Idle, slowViewModel.state.value)
        assertEquals("B", activeTitle())
        assertEquals(1, changes)
    }

    @Test
    fun `the review leaves the screen while the menu is being saved`() {
        val slow = StandardTestDispatcher(dispatcher.scheduler)
        val slowViewModel = ImportViewModel(repository, slow)
        slowViewModel.receiveText(textB)
        slow.scheduler.advanceUntilIdle()
        slowViewModel.confirm(slowViewModel.state.value as ImportState.Review)
        assertEquals(ImportState.Reading, slowViewModel.state.value)
    }

    @Test
    fun `a save that ends after Cancel does not report over the closed screen`() {
        folder.root.setWritable(false)
        assumeTrue(!folder.root.canWrite())
        val slow = StandardTestDispatcher(dispatcher.scheduler)
        val slowViewModel = ImportViewModel(repository, slow)
        slowViewModel.receiveText(textB)
        slow.scheduler.advanceUntilIdle()
        slowViewModel.confirm(slowViewModel.state.value as ImportState.Review)
        slowViewModel.cancel()
        slow.scheduler.advanceUntilIdle()
        folder.root.setWritable(true)
        assertEquals(ImportState.Idle, slowViewModel.state.value)
    }
}
