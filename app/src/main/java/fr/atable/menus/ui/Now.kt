package fr.atable.menus.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import java.time.LocalDateTime

private const val CLOCK_REFRESH_MILLIS = 15_000L

/** The phone's local time, refreshed while the screen is visible. */
@Composable
fun rememberNow(): LocalDateTime {
    val owner = LocalLifecycleOwner.current
    val now by produceState(LocalDateTime.now(), owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                value = LocalDateTime.now()
                delay(CLOCK_REFRESH_MILLIS)
            }
        }
    }
    return now
}
