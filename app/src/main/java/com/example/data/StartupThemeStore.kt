package com.example.data

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import com.example.domain.AppLanguage
import com.example.domain.BrowserPreference
import com.example.domain.SearchEngine
import com.example.domain.ThemeMode
import com.example.domain.UserPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Lightweight synchronous mirror of startup-critical preferences so MainActivity
 * knows the user's saved Appearance (System / Light / Dark) and Language *before*
 * the very first Compose splash frame renders — avoiding any white flash on cold start.
 *
 * Also syncs Android 12+ UiModeManager.setApplicationNightMode(...) so the OS itself
 * picks values-night/themes.xml on the native system launch screen before Kotlin runs.
 */
object StartupThemeStore {
    private const val PREFS_NAME = "findly_startup_prefs"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_APP_LANGUAGE = "app_language"
    private const val KEY_DEFAULT_ENGINE = "default_search_engine"
    private const val KEY_BROWSER_PREF = "browser_preference"
    private const val KEY_LAST_NIGHT_MODE = "last_applied_night_mode"
    private const val KEY_MIGRATED_FROM_DS = "migrated_from_datastore"

    fun loadInitialPreferences(
        context: Context,
        fallbackRepository: PreferencesRepository,
    ): UserPreferences {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_MIGRATED_FROM_DS, false)) {
            val existing = runCatching {
                runBlocking {
                    withTimeoutOrNull(250L) {
                        fallbackRepository.preferencesFlow.first()
                    }
                }
            }.getOrNull()
            if (existing != null) {
                saveMirror(context, existing)
                applyApplicationNightModeIfNeeded(context, existing.themeMode)
                return existing
            }
        }

        val loaded = UserPreferences(
            defaultEngine = prefs.getString(KEY_DEFAULT_ENGINE, null)
                ?.let { runCatching { SearchEngine.valueOf(it) }.getOrNull() }
                ?: SearchEngine.GOOGLE,
            themeMode = prefs.getString(KEY_THEME_MODE, null)
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            browserPreference = prefs.getString(KEY_BROWSER_PREF, null)
                ?.let { runCatching { BrowserPreference.valueOf(it) }.getOrNull() }
                ?: BrowserPreference.CHROME_PREFERRED,
            appLanguage = prefs.getString(KEY_APP_LANGUAGE, null)
                ?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
                ?: AppLanguage.SYSTEM,
        )
        applyApplicationNightModeIfNeeded(context, loaded.themeMode)
        return loaded
    }

    fun saveMirror(context: Context, preferences: UserPreferences) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_DEFAULT_ENGINE, preferences.defaultEngine.name)
            .putString(KEY_THEME_MODE, preferences.themeMode.name)
            .putString(KEY_BROWSER_PREF, preferences.browserPreference.name)
            .putString(KEY_APP_LANGUAGE, preferences.appLanguage.name)
            .putBoolean(KEY_MIGRATED_FROM_DS, true)
            .apply()
    }

    fun saveThemeMode(context: Context, themeMode: ThemeMode) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_THEME_MODE, themeMode.name)
            .putBoolean(KEY_MIGRATED_FROM_DS, true)
            .commit()
        applyApplicationNightModeIfNeeded(context, themeMode)
    }

    fun applyApplicationNightModeIfNeeded(context: Context, themeMode: ThemeMode) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val targetMode = when (themeMode) {
            ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
            ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
            ThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
        }
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getInt(KEY_LAST_NIGHT_MODE, Int.MIN_VALUE) == targetMode) return

        val uiModeManager = context.applicationContext.getSystemService(UiModeManager::class.java)
            ?: return
        uiModeManager.setApplicationNightMode(targetMode)
        prefs.edit().putInt(KEY_LAST_NIGHT_MODE, targetMode).commit()
    }
}
