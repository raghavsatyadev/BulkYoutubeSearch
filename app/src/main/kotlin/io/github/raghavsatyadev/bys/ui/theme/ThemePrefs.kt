package io.github.raghavsatyadev.bys.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Light, dark, or whatever the phone uses. */
enum class ThemeMode {
  SYSTEM,
  LIGHT,
  DARK;

  /** Whether this mode shows dark colours, given the phone's own setting. */
  fun isDark(systemDark: Boolean) =
    when (this) {
      SYSTEM -> systemDark
      LIGHT -> false
      DARK -> true
    }
}

/** The saved light/dark choice, shared by every screen and activity. */
object ThemePrefs {
  private const val FILE = "ui_prefs"
  private const val KEY = "theme_mode"
  private val state = MutableStateFlow<ThemeMode?>(null)

  fun mode(context: Context): StateFlow<ThemeMode?> {
    if (state.value == null) {
      val saved = prefs(context).getString(KEY, null)
      state.value = ThemeMode.entries.find { it.name == saved } ?: ThemeMode.SYSTEM
    }
    return state
  }

  fun set(context: Context, mode: ThemeMode) {
    state.value = mode
    prefs(context).edit { putString(KEY, mode.name) }
  }

  private fun prefs(context: Context) =
    context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
}

/** The saved choice; follows the phone until one is picked. */
@Composable
fun savedThemeMode(): ThemeMode =
  ThemePrefs.mode(LocalContext.current).collectAsState().value ?: ThemeMode.SYSTEM

/** Whether the app shows dark colours. */
@Composable fun savedDarkTheme(): Boolean = savedThemeMode().isDark(isSystemInDarkTheme())
