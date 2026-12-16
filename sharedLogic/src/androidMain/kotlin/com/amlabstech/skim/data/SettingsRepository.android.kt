package com.amlabstech.skim.data

import android.content.Context
import okio.Path.Companion.toPath

@Volatile
private var settingsInstance: SettingsRepository? = null

fun getSettingsRepository(context: Context): SettingsRepository =
    settingsInstance ?: synchronized(SettingsRepository::class) {
        settingsInstance ?: run {
            val appContext = context.applicationContext
            val dataStore = createSettingsDataStore {
                appContext.filesDir.resolve(SETTINGS_DATASTORE_FILE).absolutePath.toPath()
            }
            SettingsRepository(dataStore).also { settingsInstance = it }
        }
    }
