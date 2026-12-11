package com.njust.warmcard.core.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "warmcard_user_settings")

enum class AppThemePalette(val label: String) {
    NJUST_PURPLE("南理工紫"),
    WARM_AMBER("暖心琥珀橘")
}

data class UserSettings(
    val targetCount: Int = 60,
    val targetSpendFen: Long = 75_000L,
    val mergeMealsWithin20Min: Boolean = false,
    val themePalette: AppThemePalette = AppThemePalette.NJUST_PURPLE
)

class UserSettingsStore(private val context: Context) {

    companion object {
        private val KEY_TARGET_COUNT = intPreferencesKey("target_count")
        private val KEY_TARGET_SPEND_FEN = longPreferencesKey("target_spend_fen")
        private val KEY_MERGE_MEALS = booleanPreferencesKey("merge_meals_20m")
        private val KEY_THEME_PALETTE = stringPreferencesKey("theme_palette")
    }

    val settingsFlow: Flow<UserSettings> = context.settingsDataStore.data.map { prefs ->
        val paletteName = prefs[KEY_THEME_PALETTE]
        val palette = AppThemePalette.entries.firstOrNull { it.name == paletteName }
            ?: AppThemePalette.NJUST_PURPLE
        UserSettings(
            targetCount = prefs[KEY_TARGET_COUNT] ?: 60,
            targetSpendFen = prefs[KEY_TARGET_SPEND_FEN] ?: 75_000L,
            mergeMealsWithin20Min = prefs[KEY_MERGE_MEALS] ?: false,
            themePalette = palette
        )
    }

    suspend fun updateTargetCount(count: Int) {
        context.settingsDataStore.edit { it[KEY_TARGET_COUNT] = count.coerceIn(10, 120) }
    }

    suspend fun updateTargetSpendFen(spendFen: Long) {
        context.settingsDataStore.edit { it[KEY_TARGET_SPEND_FEN] = spendFen.coerceIn(10_000L, 300_000L) }
    }

    suspend fun updateMergeMeals(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_MERGE_MEALS] = enabled }
    }

    suspend fun updateThemePalette(palette: AppThemePalette) {
        context.settingsDataStore.edit { it[KEY_THEME_PALETTE] = palette.name }
    }
}
