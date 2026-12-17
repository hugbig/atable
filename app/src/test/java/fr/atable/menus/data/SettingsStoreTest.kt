package fr.atable.menus.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import fr.atable.menus.domain.SwitchTimes
import fr.atable.menus.domain.WidgetFormat
import fr.atable.menus.domain.WidgetStyle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalTime

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val scope = TestScope(UnconfinedTestDispatcher())
    private val settings by lazy {
        SettingsStore(PreferenceDataStoreFactory.create(scope = scope.backgroundScope) { File(folder.root, "settings.preferences_pb") })
    }

    @Test
    fun `switch times default to 11 and 18 o'clock`() = scope.runTest {
        assertEquals(SwitchTimes(LocalTime.of(11, 0), LocalTime.of(18, 0)), settings.switchTimes.first())
    }

    @Test
    fun `valid switch times are kept`() = scope.runTest {
        val times = SwitchTimes(LocalTime.of(12, 15), LocalTime.of(19, 30))
        assertTrue(settings.setSwitchTimes(times))
        assertEquals(times, settings.switchTimes.first())
    }

    @Test
    fun `invalid switch times are refused and change nothing`() = scope.runTest {
        assertFalse(settings.setSwitchTimes(SwitchTimes(LocalTime.of(19, 0), LocalTime.of(18, 0))))
        assertEquals(SwitchTimes(), settings.switchTimes.first())
    }

    @Test
    fun `the large widget shows an image by default, the small one does not`() = scope.runTest {
        val large = settings.style(WidgetFormat.LARGE).first()
        assertEquals(WidgetStyle(0xFFFF4545.toInt(), 0xFF000000.toInt(), 100, 0xFFFFFFFF.toInt(), showImage = true), large)
        assertEquals(large.copy(showImage = false), settings.style(WidgetFormat.SMALL).first())
    }

    @Test
    fun `each widget format keeps its own style`() = scope.runTest {
        val custom = WidgetStyle(0xFF5AA9FF.toInt(), 0xFF202024.toInt(), 40, 0xFFB7B7BD.toInt(), showImage = false)
        settings.setStyle(WidgetFormat.LARGE, custom)
        assertEquals(custom, settings.style(WidgetFormat.LARGE).first())
        assertEquals(WidgetStyle.default(WidgetFormat.SMALL), settings.style(WidgetFormat.SMALL).first())
    }

    @Test
    fun `opacity is kept between 0 and 100`() = scope.runTest {
        settings.setStyle(WidgetFormat.SMALL, WidgetStyle.default(WidgetFormat.SMALL).copy(backgroundAlpha = 250))
        assertEquals(100, settings.style(WidgetFormat.SMALL).first().backgroundAlpha)
        settings.setStyle(WidgetFormat.SMALL, WidgetStyle.default(WidgetFormat.SMALL).copy(backgroundAlpha = -5))
        assertEquals(0, settings.style(WidgetFormat.SMALL).first().backgroundAlpha)
    }

    @Test
    fun `shopping ticks are kept until they are cleared`() = scope.runTest {
        assertEquals(emptySet<String>(), settings.checkedShopping.first())
        settings.setChecked("Crèmerie|12 œufs", true)
        settings.setChecked("Boucherie|1 poulet", true)
        settings.setChecked("Crèmerie|12 œufs", false)
        assertEquals(setOf("Boucherie|1 poulet"), settings.checkedShopping.first())
        settings.clearChecked()
        assertEquals(emptySet<String>(), settings.checkedShopping.first())
    }
}
