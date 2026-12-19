package com.amlabstech.skim.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okio.Path

internal const val SETTINGS_DATASTORE_FILE = "skim_settings.preferences_pb"

fun createSettingsDataStore(producePath: () -> Path): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(produceFile = producePath)

class SettingsRepository(private val dataStore: DataStore<Preferences>) {

    private object Keys {
        val NOTIFY_NEW_ARTICLES = booleanPreferencesKey("notify_new_articles")
        val HAS_PROMPTED_NOTIFICATION_PERMISSION = booleanPreferencesKey("has_prompted_notification_permission")
        val OPEN_LINKS_IN = stringPreferencesKey("open_links_in")
        val TEXT_SIZE_PX = intPreferencesKey("text_size_px")
        val THEME = stringPreferencesKey("theme")
        val ZOOM_TYPE = stringPreferencesKey("zoom_type")
    }

    val settings: Flow<AppSettings> = dataStore.data.map { prefs ->
        AppSettings(
            notifyNewArticles = prefs[Keys.NOTIFY_NEW_ARTICLES] ?: true,
            hasPromptedNotificationPermission = prefs[Keys.HAS_PROMPTED_NOTIFICATION_PERMISSION] ?: false,
            openLinksIn = prefs[Keys.OPEN_LINKS_IN]
                ?.let { name -> OpenLinksIn.entries.firstOrNull { it.name == name } }
                ?: OpenLinksIn.InAppBrowser,
            textSizePx = prefs[Keys.TEXT_SIZE_PX] ?: 16,
            theme = prefs[Keys.THEME]
                ?.let { name -> AppTheme.entries.firstOrNull { it.name == name } }
                ?: AppTheme.System,
            zoomType = prefs[Keys.ZOOM_TYPE]
                ?.let { name -> ZoomType.entries.firstOrNull { it.name == name } }
                ?: ZoomType.TextZoom,
        )
    }

    suspend fun setNotifyNewArticles(enabled: Boolean) {
        dataStore.edit { it[Keys.NOTIFY_NEW_ARTICLES] = enabled }
    }

    suspend fun setHasPromptedNotificationPermission(prompted: Boolean) {
        dataStore.edit { it[Keys.HAS_PROMPTED_NOTIFICATION_PERMISSION] = prompted }
    }

    suspend fun setOpenLinksIn(option: OpenLinksIn) {
        dataStore.edit { it[Keys.OPEN_LINKS_IN] = option.name }
    }

    suspend fun setTextSizePx(sizePx: Int) {
        dataStore.edit { it[Keys.TEXT_SIZE_PX] = sizePx }
    }

    suspend fun setTheme(theme: AppTheme) {
        dataStore.edit { it[Keys.THEME] = theme.name }
    }

    suspend fun setZoomType(zoomType: ZoomType) {
        dataStore.edit { it[Keys.ZOOM_TYPE] = zoomType.name }
    }
}