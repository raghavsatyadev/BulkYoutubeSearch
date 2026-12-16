package io.github.raghavsatyadev.bys.ui.theme

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The saved light/dark choice, shared by every screen and activity. */
object ThemePrefs {
  private const val FILE = "ui_prefs"
  private const val KEY = "theme_mode"
  private val state = MutableStateFlow<AppThemeMode?>(null)

  fun mode(context: Context): StateFlow<AppThemeMode?> {
    // A legacy "SYSTEM" value falls back to AppKit's default (dark).
    if (state.value == null)
      state.value = AppThemeMode.fromStorage(prefs(context).getString(KEY, null))
    return state
  }

  fun set(context: Context, mode: AppThemeMode) {
    state.value = mode
    prefs(context).edit { putString(KEY, mode.toStorage()) }
    applyNightMode(context)
  }

  /**
   * Gives the system the app's choice, so the splash screen and XML themes follow it instead of the
   * device's night mode. Android 12+ keeps it for the next launch. Activities alive during a change
   * must handle `uiMode` themselves, or the recreation cuts the theme reveal short.
   */
  fun applyNightMode(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val night =
      if (mode(context).value?.isDark == false) UiModeManager.MODE_NIGHT_NO
      else UiModeManager.MODE_NIGHT_YES
    context.getSystemService(UiModeManager::class.java).setApplicationNightMode(night)
  }

  private fun prefs(context: Context) =
    context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
}

/** The saved light/dark choice. */
@Composable
fun savedThemeMode(): AppThemeMode =
  ThemePrefs.mode(LocalContext.current).collectAsState().value ?: AppThemeMode.DARK

/** Whether the app shows dark colours. */
@Composable fun savedDarkTheme(): Boolean = savedThemeMode().isDark
