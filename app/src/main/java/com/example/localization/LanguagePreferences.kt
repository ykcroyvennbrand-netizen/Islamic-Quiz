package com.example.localization

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "islamic_quiz_prefs")

class LanguagePreferences(private val context: Context) {
    private object Keys {
        val SELECTED_LANGUAGE = stringPreferencesKey("selected_language")
        val LANGUAGE_ONBOARDED = booleanPreferencesKey("language_onboarded")
    }

    val languageFlow: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[Keys.SELECTED_LANGUAGE])
    }

    val isLanguageSelectedFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.LANGUAGE_ONBOARDED] == true
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SELECTED_LANGUAGE] = language.code
            prefs[Keys.LANGUAGE_ONBOARDED] = true
        }
    }
}
