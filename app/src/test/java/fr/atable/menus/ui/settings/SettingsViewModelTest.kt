package fr.atable.menus.ui.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import fr.atable.menus.data.SettingsStore
import fr.atable.menus.domain.Accent
import fr.atable.menus.domain.SwitchTimes
import fr.atable.menus.domain.WidgetFormat
import fr.atable.menus.domain.WidgetStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalTime

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val dispatcher = UnconfinedTestDispatcher()
    private val scope = TestScope(dispatcher)
    private val settings by lazy {
        SettingsStore(PreferenceDataStoreFactory.create(scope = scope.backgroundScope) { File(folder.root, "settings.preferences_pb") })
    }
    private var updates = 0
    private val viewModel by lazy { SettingsViewModel(settings, onChanged = { updates++ }) }

    private val black = 0xFF000000.toInt()
    private val white = 0xFFFFFFFF.toInt()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `lunch cannot start after dinner`() = scope.runTest {
        viewModel.setLunch(LocalTime.of(19, 0))
        assertEquals(SettingsError.LUNCH_NOT_BEFORE_DINNER, viewModel.error.value)
        assertEquals(SwitchTimes(), settings.switchTimes.first())
        assertEquals(0, updates)
    }

    @Test
    fun `dinner cannot start before lunch`() = scope.runTest {
        viewModel.setDinner(LocalTime.of(10, 0))
        assertEquals(SettingsError.LUNCH_NOT_BEFORE_DINNER, viewModel.error.value)
        assertEquals(SwitchTimes(), settings.switchTimes.first())
    }

    @Test
    fun `a valid time is kept, redraws the widgets and clears the error`() = scope.runTest {
        viewModel.setLunch(LocalTime.of(19, 0))
        viewModel.setLunch(LocalTime.of(12, 0))
        assertNull(viewModel.error.value)
        assertEquals(SwitchTimes(LocalTime.of(12, 0), LocalTime.of(18, 0)), settings.switchTimes.first())
        assertEquals(1, updates)
        viewModel.setDinner(LocalTime.of(19, 30))
        assertEquals(SwitchTimes(LocalTime.of(12, 0), LocalTime.of(19, 30)), settings.switchTimes.first())
        assertEquals(2, updates)
    }

    @Test
    fun `a style is kept for its own format and redraws the widgets`() = scope.runTest {
        val style = WidgetStyle.default(WidgetFormat.SMALL).copy(backgroundAlpha = 40, showImage = true)
        viewModel.setStyle(WidgetFormat.SMALL, style)
        assertEquals(style, settings.style(WidgetFormat.SMALL).first())
        assertEquals(WidgetStyle.default(WidgetFormat.LARGE), settings.style(WidgetFormat.LARGE).first())
        assertEquals(1, updates)
    }

    @Test
    fun `black text on an opaque black background is flagged`() {
        val style = WidgetStyle(accent = white, background = black, backgroundAlpha = 100, text = black, showImage = false)
        assertTrue(lowContrast(style))
        assertFalse(lowContrast(style.copy(text = white)))
    }

    @Test
    fun `contrast is not judged on a mostly transparent background`() {
        val style = WidgetStyle(accent = white, background = black, backgroundAlpha = 20, text = black, showImage = false)
        assertFalse(lowContrast(style))
        assertTrue(lowContrast(style.copy(backgroundAlpha = 50)))
    }

    @Test
    fun `an accent that cannot be read on the background is flagged too`() {
        val style = WidgetStyle(accent = 0xFF101010.toInt(), background = black, backgroundAlpha = 100, text = white, showImage = false)
        assertTrue(lowContrast(style))
    }

    @Test
    fun `choosing an accent keeps it and redraws the widgets`() = scope.runTest {
        viewModel.setAccent(Accent.MAUVE)
        assertEquals(Accent.MAUVE, settings.accent.first())
        assertEquals(1, updates)
    }
}
