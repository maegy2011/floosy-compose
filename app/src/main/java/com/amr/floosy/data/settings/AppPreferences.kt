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

/** وضع العرض الثلاثي (نظير UiTheme.mode في التطبيق القديم: تلقائي/نهاري/ليلي). */
enum class ThemeMode(val stored: String, val label: String) {
    AUTO("auto", "تلقائي مع النظام"),
    LIGHT("light", "نهاري"),
    DARK("dark", "ليلي");

    companion object {
        fun fromStored(value: String?): ThemeMode =
            values().firstOrNull { it.stored == value } ?: AUTO
    }
}

@Singleton
class AppPreferences @Inject constructor(@ApplicationContext private val context: Context) {

    private val darkThemeKey = booleanPreferencesKey("dark_theme")
    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val pageColorsKey = stringPreferencesKey("page_colors")
    private val onboardedKey = booleanPreferencesKey("onboarded")

    /**
     * وضع العرض المحفوظ. الترحيل من المفتاح القديم dark_theme:
     * لو مفيش theme_mode بعد وكان dark_theme=true يبقى DARK، غير كده AUTO.
     */
    val themeMode: Flow<ThemeMode> = context.floosySettingsStore.data.map { prefs ->
        val stored = prefs[themeModeKey]
        if (stored != null) ThemeMode.fromStored(stored)
        else if (prefs[darkThemeKey] == true) ThemeMode.DARK else ThemeMode.AUTO
    }

    /** واجهة الوضع الداكن القديمة — تفضل شغالة: true فقط في وضع DARK. */
    val darkTheme: Flow<Boolean> = themeMode.map { it == ThemeMode.DARK }
    val pageColors: Flow<String> = context.floosySettingsStore.data.map { it[pageColorsKey] ?: "" }
    val onboarded: Flow<Boolean> = context.floosySettingsStore.data.map { it[onboardedKey] ?: false }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.floosySettingsStore.edit {
            it[themeModeKey] = mode.stored
            // إبقاء المفتاح القديم متزامنًا مع الوضع الجديد.
            it[darkThemeKey] = mode == ThemeMode.DARK
        }
    }

    /** توافق للخلف: true = ليلي، false = تلقائي مع النظام. */
    suspend fun setDarkTheme(value: Boolean) {
        setThemeMode(if (value) ThemeMode.DARK else ThemeMode.AUTO)
    }

    suspend fun setPageColors(json: String) {
        context.floosySettingsStore.edit { it[pageColorsKey] = json }
    }

    suspend fun setOnboarded(value: Boolean) {
        context.floosySettingsStore.edit { it[onboardedKey] = value }
    }

    suspend fun getDarkThemeOnce(): Boolean = darkTheme.first()

    suspend fun getThemeModeOnce(): ThemeMode = themeMode.first()
}
