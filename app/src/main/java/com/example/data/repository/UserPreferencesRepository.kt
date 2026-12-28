package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.AreaUnit
import com.example.core.model.LinearUnit
import com.example.core.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.measurePreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "measure_anything_prefs"
)

data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val defaultLinearUnit: LinearUnit = LinearUnit.CENTIMETERS,
    val defaultAreaUnit: AreaUnit = AreaUnit.SQ_METERS,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val showConfidenceWarnings: Boolean = true,
    val showPlaneGrid: Boolean = true,
    val hapticFeedback: Boolean = true
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val DEFAULT_LINEAR_UNIT = stringPreferencesKey("default_linear_unit")
        val DEFAULT_AREA_UNIT = stringPreferencesKey("default_area_unit")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SHOW_CONFIDENCE_WARNINGS = booleanPreferencesKey("show_confidence_warnings")
        val SHOW_PLANE_GRID = booleanPreferencesKey("show_plane_grid")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
    }

    val preferences: Flow<UserPreferences> = context.measurePreferencesDataStore.data.map { prefs ->
        UserPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            defaultLinearUnit = LinearUnit.fromCode(prefs[Keys.DEFAULT_LINEAR_UNIT] ?: LinearUnit.CENTIMETERS.code),
            defaultAreaUnit = AreaUnit.fromCode(prefs[Keys.DEFAULT_AREA_UNIT] ?: AreaUnit.SQ_METERS.code),
            themeMode = ThemeMode.fromCode(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.code),
            showConfidenceWarnings = prefs[Keys.SHOW_CONFIDENCE_WARNINGS] ?: true,
            showPlaneGrid = prefs[Keys.SHOW_PLANE_GRID] ?: true,
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.measurePreferencesDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setDefaultLinearUnit(unit: LinearUnit) {
        context.measurePreferencesDataStore.edit { it[Keys.DEFAULT_LINEAR_UNIT] = unit.code }
    }

    suspend fun setDefaultAreaUnit(unit: AreaUnit) {
        context.measurePreferencesDataStore.edit { it[Keys.DEFAULT_AREA_UNIT] = unit.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.measurePreferencesDataStore.edit { it[Keys.THEME_MODE] = mode.code }
    }

    suspend fun setShowConfidenceWarnings(enabled: Boolean) {
        context.measurePreferencesDataStore.edit { it[Keys.SHOW_CONFIDENCE_WARNINGS] = enabled }
    }

    suspend fun setShowPlaneGrid(enabled: Boolean) {
        context.measurePreferencesDataStore.edit { it[Keys.SHOW_PLANE_GRID] = enabled }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.measurePreferencesDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }
}
