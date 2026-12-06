package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.BrowserSettings
import com.example.data.model.SearchEngine
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "tx_nova_settings")

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val JAVASCRIPT_ENABLED = booleanPreferencesKey("javascript_enabled")
        val DESKTOP_SITE_DEFAULT = booleanPreferencesKey("desktop_site_default")
        val BLOCK_THIRD_PARTY_COOKIES = booleanPreferencesKey("block_third_party_cookies")
        val CLEAR_DATA_ON_EXIT = booleanPreferencesKey("clear_data_on_exit")
        val SEARCH_SUGGESTIONS = booleanPreferencesKey("search_suggestions")
        val SHOW_QUICK_SHORTCUTS = booleanPreferencesKey("show_quick_shortcuts")
        val SHOW_GREETING = booleanPreferencesKey("show_greeting")
        val OPEN_DOWNLOADS_ON_START = booleanPreferencesKey("open_downloads_on_start")
    }

    val settingsFlow: Flow<BrowserSettings> = context.settingsDataStore.data.map { prefs ->
        BrowserSettings(
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.DARK,
            searchEngine = prefs[Keys.SEARCH_ENGINE]
                ?.let { runCatching { SearchEngine.valueOf(it) }.getOrNull() }
                ?: SearchEngine.DUCKDUCKGO,
            javaScriptEnabled = prefs[Keys.JAVASCRIPT_ENABLED] ?: true,
            desktopSiteDefault = prefs[Keys.DESKTOP_SITE_DEFAULT] ?: false,
            blockThirdPartyCookies = prefs[Keys.BLOCK_THIRD_PARTY_COOKIES] ?: true,
            clearDataOnExit = prefs[Keys.CLEAR_DATA_ON_EXIT] ?: true,
            searchSuggestionsEnabled = prefs[Keys.SEARCH_SUGGESTIONS] ?: true,
            showQuickShortcuts = prefs[Keys.SHOW_QUICK_SHORTCUTS] ?: false,
            showGreeting = prefs[Keys.SHOW_GREETING] ?: true,
            openDownloadsOnStart = prefs[Keys.OPEN_DOWNLOADS_ON_START] ?: true,
        )
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateSearchEngine(engine: SearchEngine) {
        context.settingsDataStore.edit { it[Keys.SEARCH_ENGINE] = engine.name }
    }

    suspend fun setJavaScriptEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.JAVASCRIPT_ENABLED] = enabled }
    }

    suspend fun setDesktopSiteDefault(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.DESKTOP_SITE_DEFAULT] = enabled }
    }

    suspend fun setBlockThirdPartyCookies(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.BLOCK_THIRD_PARTY_COOKIES] = enabled }
    }

    suspend fun setClearDataOnExit(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.CLEAR_DATA_ON_EXIT] = enabled }
    }

    suspend fun setSearchSuggestionsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SEARCH_SUGGESTIONS] = enabled }
    }

    suspend fun setShowQuickShortcuts(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SHOW_QUICK_SHORTCUTS] = enabled }
    }

    suspend fun setShowGreeting(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SHOW_GREETING] = enabled }
    }

    suspend fun setOpenDownloadsOnStart(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.OPEN_DOWNLOADS_ON_START] = enabled }
    }
}
