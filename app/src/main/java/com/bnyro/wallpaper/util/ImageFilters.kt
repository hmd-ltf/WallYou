package com.bnyro.wallpaper.util

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.bnyro.wallpaper.R

/**
 * The image filters set in the Edit sheet. They are stored globally, so they're also used when
 * saving a wallpaper, by the Edit sheet's Apply and by wallpaper changer rules with
 * "Apply image filters" turned on, until they're reset.
 */
data class ImageFilters(
    val blur: Float = 0f,
    val contrast: Float = 1f,
    val brightness: Float = 1f,
    val hue: Float = 1f,
    val grayscale: Boolean = false,
    val invert: Boolean = false
) {
    /** Whether any filter changes the image. */
    val isActive: Boolean get() = activeFilterNames().isNotEmpty()

    /** String resources of the filters that change the image, in the order of the Edit sheet. */
    fun activeFilterNames(): List<Int> = listOfNotNull(
        R.string.blur.takeIf { blur.toInt() != 0 },
        R.string.contrast.takeIf { contrast != DEFAULT.contrast },
        R.string.brightness.takeIf { brightness != DEFAULT.brightness },
        R.string.hue.takeIf { hue != DEFAULT.hue },
        R.string.grayscale.takeIf { grayscale },
        R.string.invert_wallpaper.takeIf { invert }
    )

    /** e.g. "Blur, Grayscale" */
    fun describe(context: Context) = activeFilterNames().joinToString(", ") { context.getString(it) }

    companion object {
        val DEFAULT = ImageFilters()

        private val keys = setOf(
            Preferences.blurKey,
            Preferences.contrastKey,
            Preferences.brightnessKey,
            Preferences.hueKey,
            Preferences.grayscaleKey,
            Preferences.invertKey
        )

        fun fromPrefs() = ImageFilters(
            blur = Preferences.getFloat(Preferences.blurKey, DEFAULT.blur),
            contrast = Preferences.getFloat(Preferences.contrastKey, DEFAULT.contrast),
            brightness = Preferences.getFloat(Preferences.brightnessKey, DEFAULT.brightness),
            hue = Preferences.getFloat(Preferences.hueKey, DEFAULT.hue),
            grayscale = Preferences.getBoolean(Preferences.grayscaleKey, DEFAULT.grayscale),
            invert = Preferences.getBoolean(Preferences.invertKey, DEFAULT.invert)
        )

        /** Turns all filters off. The resize method isn't a filter and is kept. */
        fun reset() = Preferences.edit {
            putFloat(Preferences.blurKey, DEFAULT.blur)
            putFloat(Preferences.contrastKey, DEFAULT.contrast)
            putFloat(Preferences.brightnessKey, DEFAULT.brightness)
            putFloat(Preferences.hueKey, DEFAULT.hue)
            putBoolean(Preferences.grayscaleKey, DEFAULT.grayscale)
            putBoolean(Preferences.invertKey, DEFAULT.invert)
        }

        /** The stored filters, updated whenever they change. */
        @Composable
        fun rememberStored(): State<ImageFilters> {
            val state = remember { mutableStateOf(fromPrefs()) }
            DisposableEffect(Unit) {
                // SharedPreferences only keeps a weak reference to the listener
                val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                    if (key == null || key in keys) state.value = fromPrefs()
                }
                Preferences.registerListener(listener)
                state.value = fromPrefs()
                onDispose { Preferences.unregisterListener(listener) }
            }
            return state
        }
    }
}
