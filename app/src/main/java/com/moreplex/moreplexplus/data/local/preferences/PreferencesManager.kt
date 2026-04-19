package com.moreplex.moreplexplus.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.moreplex.moreplexplus.core.util.Constants
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "moreplex_preferences")

@Singleton
class PreferencesManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    
    private val dataStore = context.dataStore
    
    // Preference Keys
    private object PreferencesKeys {
        val AUTH_TOKEN = stringPreferencesKey(Constants.PREF_AUTH_TOKEN)
        val CSRF_TOKEN = stringPreferencesKey(Constants.PREF_CSRF_TOKEN)
        val USER_ID = intPreferencesKey(Constants.PREF_USER_ID)
        val PROFILE_ID = stringPreferencesKey(Constants.PREF_PROFILE_ID)
        val PROFILE_NAME = stringPreferencesKey("profile_name")
        val LOCALE = stringPreferencesKey(Constants.PREF_LOCALE)
        val IS_LOGGED_IN = booleanPreferencesKey(Constants.PREF_IS_LOGGED_IN)
    }
    
    // Auth Token
    val authToken: Flow<String?> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.AUTH_TOKEN]
    }
    
    suspend fun saveAuthToken(token: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.AUTH_TOKEN] = token
        }
    }
    
    // CSRF Token
    val csrfToken: Flow<String?> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.CSRF_TOKEN]
    }
    
    suspend fun saveCsrfToken(token: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.CSRF_TOKEN] = token
        }
    }
    
    // User ID
    val userId: Flow<Int?> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.USER_ID]
    }
    
    suspend fun saveUserId(id: Int) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.USER_ID] = id
        }
    }
    
    // Profile ID
    val profileId: Flow<String?> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.PROFILE_ID]
    }
    
    suspend fun saveProfileId(id: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.PROFILE_ID] = id
        }
    }
    
    // Profile Name
    val profileName: Flow<String?> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.PROFILE_NAME]
    }
    
    suspend fun saveProfileName(name: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.PROFILE_NAME] = name
        }
    }
    
    // Locale
    val locale: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.LOCALE] ?: Constants.DEFAULT_LOCALE
    }
    
    suspend fun saveLocale(locale: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.LOCALE] = locale
        }
    }
    
    // Language (alias for locale)
    fun getLanguage(): Flow<String> = locale
    
    suspend fun saveLanguage(language: String) {
        saveLocale(language)
    }
    
    suspend fun getLanguageValue(): String {
        return dataStore.data.map { preferences ->
            preferences[PreferencesKeys.LOCALE] ?: Constants.DEFAULT_LOCALE
        }.first()
    }
    
    // Is Logged In
    val isLoggedIn: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.IS_LOGGED_IN] ?: false
    }
    
    suspend fun saveLoginState(isLoggedIn: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.IS_LOGGED_IN] = isLoggedIn
        }
    }
    
    // Clear all data (logout)
    suspend fun clearAll() {
        dataStore.edit { preferences ->
            preferences.clear()
        }
    }
    
    // Clear auth data only
    suspend fun clearAuthData() {
        dataStore.edit { preferences ->
            preferences.remove(PreferencesKeys.AUTH_TOKEN)
            preferences.remove(PreferencesKeys.CSRF_TOKEN)
            preferences.remove(PreferencesKeys.USER_ID)
            preferences.remove(PreferencesKeys.PROFILE_ID)
            preferences.remove(PreferencesKeys.PROFILE_NAME)
            preferences.remove(PreferencesKeys.IS_LOGGED_IN)
        }
    }
}
