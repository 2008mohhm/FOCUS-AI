package com.focusai.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.focusDataStore by preferencesDataStore(name = "focus_preferences")

class FocusPreferences(private val context: Context) {
    private val monitoringKey = booleanPreferencesKey("usage_monitoring_enabled")

    val monitoringEnabled: Flow<Boolean> = context.focusDataStore.data.map { preferences ->
        preferences[monitoringKey] ?: false
    }

    suspend fun setMonitoringEnabled(enabled: Boolean) {
        context.focusDataStore.edit { it[monitoringKey] = enabled }
    }
}
