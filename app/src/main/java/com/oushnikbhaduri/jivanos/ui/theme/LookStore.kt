package com.oushnikbhaduri.jivanos.ui.theme

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ColorMode(val label: String) { PHONE("Phone"), LIGHT("Light"), DARK("Dark") }

data class LookSettings(
    val theme: String = Palettes.all.first().name,
    val mode: ColorMode = ColorMode.PHONE,
    val lessMotion: Boolean = false,
    val vibrate: Boolean = true,
)

/** Settings of this phone only. They hold nothing personal and are not part of a backup. */
class LookStore(context: Context) {
    private val stored = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
    private val current = MutableStateFlow(read())
    val settings = current.asStateFlow()

    fun set(settings: LookSettings) {
        stored.edit()
            .putString("theme", settings.theme)
            .putString("mode", settings.mode.name)
            .putBoolean("lessMotion", settings.lessMotion)
            .putBoolean("vibrate", settings.vibrate)
            .apply()
        current.value = settings
    }

    private fun read(): LookSettings {
        val first = LookSettings()
        return LookSettings(
            theme = stored.getString("theme", null) ?: first.theme,
            mode = ColorMode.entries.find { it.name == stored.getString("mode", null) } ?: first.mode,
            lessMotion = stored.getBoolean("lessMotion", first.lessMotion),
            vibrate = stored.getBoolean("vibrate", first.vibrate),
        )
    }

    companion object {
        const val NAME = "look"
    }
}
