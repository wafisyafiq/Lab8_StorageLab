package com.example.storagelab

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

// Top-level singleton declaration (includes Modification C migration from Task 4's app_prefs)
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "settings",
    produceMigrations = { ctx ->
        listOf(SharedPreferencesMigration(ctx, "app_prefs"))
    }
)

object Keys {
    val NAME = stringPreferencesKey("name")
    val AGE = intPreferencesKey("age")
    val DARK = booleanPreferencesKey("dark")
    val FONT_SIZE = intPreferencesKey("font_size") // 0 = Small, 1 = Medium, 2 = Large
}