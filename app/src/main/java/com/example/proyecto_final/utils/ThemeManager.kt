package com.example.proyecto_final.utils

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

object ThemeManager {
    private const val PREFS_NAME = "theme_prefs"
    private const val KEY_DARK_MODE = "is_dark_mode"

    // Aplicar tema (Sistema)
    fun applyTheme(context: Context) {
        val mode = if (isDarkMode(context)) 
            AppCompatDelegate.MODE_NIGHT_YES 
        else 
            AppCompatDelegate.MODE_NIGHT_NO
        AppCompatDelegate.setDefaultNightMode(mode)
    }

    // Guardar preferencia de tema
    fun setDarkMode(context: Context, isDark: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_DARK_MODE, isDark).apply()
        applyTheme(context)
    }

    // Consultar estado de tema
    fun isDarkMode(context: Context): Boolean = 
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_DARK_MODE, false)
}
