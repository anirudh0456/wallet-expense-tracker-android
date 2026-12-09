package com.wallet.expensetracker.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "wallet_prefs")

class Prefs(private val context: Context) {

    private val themeKey = stringPreferencesKey("theme")
    private val onboardedKey = booleanPreferencesKey("onboarded")

    val theme: Flow<String> = context.dataStore.data.map { it[themeKey] ?: "system" }
    val onboarded: Flow<Boolean> = context.dataStore.data.map { it[onboardedKey] ?: false }

    suspend fun setTheme(value: String) {
        context.dataStore.edit { it[themeKey] = value }
    }

    suspend fun completeOnboarding() {
        context.dataStore.edit { it[onboardedKey] = true }
    }
}
