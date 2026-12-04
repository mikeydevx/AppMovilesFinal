package org.utl.cloishop

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppTheme { SYSTEM, LIGHT, DARK }

// Preferencias del dispositivo, independientes de la cuenta y de la sesión.
class AppSettings(context: Context) {
    private val prefs = context.getSharedPreferences("apariencia", Context.MODE_PRIVATE)
    private val _theme = MutableStateFlow(
        AppTheme.entries.firstOrNull { it.name == prefs.getString("tema", null) } ?: AppTheme.SYSTEM
    )
    val theme = _theme.asStateFlow()

    fun setTheme(value: AppTheme) {
        prefs.edit { putString("tema", value.name) }
        _theme.value = value
    }
}
