package com.amr.floosy.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.floosySettingsStore: DataStore<Preferences> by preferencesDataStore(name = "floosy_settings")

@Singleton
class AppPreferences @Inject constructor(@ApplicationContext private val context: Context) {

    private val darkThemeKey = booleanPreferencesKey("dark_theme")
    private val pageColorsKey = stringPreferencesKey("page_colors")
    private val onboardedKey = booleanPreferencesKey("onboarded")

    val darkTheme: Flow<Boolean> = context.floosySettingsStore.data.map { it[darkThemeKey] ?: false }
    val pageColors: Flow<String> = context.floosySettingsStore.data.map { it[pageColorsKey] ?: "" }
    val onboarded: Flow<Boolean> = context.floosySettingsStore.data.map { it[onboardedKey] ?: false }

    suspend fun setDarkTheme(value: Boolean) {
        context.floosySettingsStore.edit { it[darkThemeKey] = value }
    }

    suspend fun setPageColors(json: String) {
        context.floosySettingsStore.edit { it[pageColorsKey] = json }
    }

    suspend fun setOnboarded(value: Boolean) {
        context.floosySettingsStore.edit { it[onboardedKey] = value }
    }

    suspend fun getDarkThemeOnce(): Boolean = darkTheme.first()
}
