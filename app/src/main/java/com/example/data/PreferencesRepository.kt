package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AppLanguage
import com.example.domain.BrowserPreference
import com.example.domain.SearchEngine
import com.example.domain.ThemeMode
import com.example.domain.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.findlyPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "findly_preferences"
)

interface PreferencesRepository {
    val preferencesFlow: Flow<UserPreferences>
    suspend fun setDefaultEngine(engine: SearchEngine)
    suspend fun setThemeMode(themeMode: ThemeMode)
    suspend fun setBrowserPreference(browserPreference: BrowserPreference)
    suspend fun setAppLanguage(language: AppLanguage)
}

class DataStorePreferencesRepository(
    private val dataStore: DataStore<Preferences>,
) : PreferencesRepository {

    constructor(context: Context) : this(context.applicationContext.findlyPreferencesDataStore)

    private object Keys {
        val DEFAULT_ENGINE = stringPreferencesKey("default_search_engine")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val BROWSER_PREFERENCE = stringPreferencesKey("browser_preference")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
    }

    override val preferencesFlow: Flow<UserPreferences> = dataStore.data.map { prefs ->
        UserPreferences(
            defaultEngine = prefs[Keys.DEFAULT_ENGINE]
                ?.let { raw -> runCatching { SearchEngine.valueOf(raw) }.getOrNull() }
                ?: SearchEngine.GOOGLE,
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { raw -> runCatching { ThemeMode.valueOf(raw) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            browserPreference = prefs[Keys.BROWSER_PREFERENCE]
                ?.let { raw -> runCatching { BrowserPreference.valueOf(raw) }.getOrNull() }
                ?: BrowserPreference.CHROME_PREFERRED,
            appLanguage = prefs[Keys.APP_LANGUAGE]
                ?.let { raw -> runCatching { AppLanguage.valueOf(raw) }.getOrNull() }
                ?: AppLanguage.SYSTEM,
        )
    }

    override suspend fun setDefaultEngine(engine: SearchEngine) {
        dataStore.edit { prefs -> prefs[Keys.DEFAULT_ENGINE] = engine.name }
    }

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        dataStore.edit { prefs -> prefs[Keys.THEME_MODE] = themeMode.name }
    }

    override suspend fun setBrowserPreference(browserPreference: BrowserPreference) {
        dataStore.edit { prefs -> prefs[Keys.BROWSER_PREFERENCE] = browserPreference.name }
    }

    override suspend fun setAppLanguage(language: AppLanguage) {
        dataStore.edit { prefs -> prefs[Keys.APP_LANGUAGE] = language.name }
    }
}
