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
        val PROFILE_PICTURE = stringPreferencesKey("profile_picture")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val USER_FIRST_NAME = stringPreferencesKey("user_first_name")
        val USER_PHONE_NUMBER = stringPreferencesKey("user_phone_number")
        val USER_COUNTRY = stringPreferencesKey("user_country")
        val USER_SUBSCRIBED = booleanPreferencesKey("user_subscribed")
        val EMAIL_VERIFIED = booleanPreferencesKey("email_verified")
        val LOCALE = stringPreferencesKey(Constants.PREF_LOCALE)
        val IS_LOGGED_IN = booleanPreferencesKey(Constants.PREF_IS_LOGGED_IN)
        val PAYMENT_REFERENCE = stringPreferencesKey("payment_reference")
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

    // Profile Picture (URL of the selected profile's avatar)
    val profilePicture: Flow<String?> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.PROFILE_PICTURE]
    }

    suspend fun saveProfilePicture(url: String?) {
        dataStore.edit { preferences ->
            if (url.isNullOrBlank()) preferences.remove(PreferencesKeys.PROFILE_PICTURE)
            else preferences[PreferencesKeys.PROFILE_PICTURE] = url
        }
    }

    // User email (used for the anti-piracy watermark, matching the frontend)
    val userEmail: Flow<String?> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.USER_EMAIL]
    }

    suspend fun saveUserEmail(email: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.USER_EMAIL] = email
        }
    }

    // User first name (for the dashboard "Welcome back" greeting)
    val userFirstName: Flow<String?> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.USER_FIRST_NAME]
    }

    suspend fun saveUserFirstName(name: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.USER_FIRST_NAME] = name
        }
    }

    // User phone number
    val userPhoneNumber: Flow<String?> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.USER_PHONE_NUMBER]
    }

    suspend fun saveUserPhoneNumber(phoneNumber: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.USER_PHONE_NUMBER] = phoneNumber
        }
    }

    // User country — used to gate the VTU modules (airtime/data/electricity/TV) to Nigeria only.
    val userCountry: Flow<String?> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.USER_COUNTRY]
    }

    suspend fun saveUserCountry(country: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.USER_COUNTRY] = country
        }
    }

    // Whether the user has an active subscription — gates the content modules
    // (Movies / Live TV / Offline Movies / Learn).
    val userSubscribed: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.USER_SUBSCRIBED] ?: false
    }

    suspend fun saveUserSubscribed(subscribed: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.USER_SUBSCRIBED] = subscribed
        }
    }

    // Whether the user's email is verified — gates all authenticated areas.
    val emailVerified: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.EMAIL_VERIFIED] ?: false
    }

    suspend fun saveEmailVerified(verified: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.EMAIL_VERIFIED] = verified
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
    
    // Payment Reference (for payment verification like frontend cookies)
    val paymentReference: Flow<String?> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.PAYMENT_REFERENCE]
    }
    
    suspend fun savePaymentReference(reference: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.PAYMENT_REFERENCE] = reference
        }
    }
    
    suspend fun clearPaymentReference() {
        dataStore.edit { preferences ->
            preferences.remove(PreferencesKeys.PAYMENT_REFERENCE)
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
            preferences.remove(PreferencesKeys.PROFILE_PICTURE)
            preferences.remove(PreferencesKeys.IS_LOGGED_IN)
        }
    }
}
