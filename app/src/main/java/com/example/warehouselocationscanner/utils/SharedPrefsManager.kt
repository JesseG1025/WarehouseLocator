package com.example.warehouselocationscanner.utils

import android.content.Context
import android.content.SharedPreferences

import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Utility class to handle saving and retrieving data from SharedPreferences.
 * Used for securely storing the authentication token after a successful login.
 */
class SharedPrefsManager(context: Context) {
    
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs: SharedPreferences = EncryptedSharedPreferences.create(
        context,
        PREF_NAME,
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    companion object {
        private const val PREF_NAME = "scanner_prefs"
        private const val KEY_TOKEN = "auth_token"
        // Key for storing the authenticated user's role string (e.g. "admin,ordertaker,salesperson")
        private const val KEY_USER_ROLE = "user_role"
    }

    /**
     * Saves the authentication token.
     */
    fun saveToken(token: String) {
        prefs.edit().putString(KEY_TOKEN, token).apply()
    }

    /**
     * Retrieves the authentication token. Returns null if not found.
     */
    fun getToken(): String? {
        return prefs.getString(KEY_TOKEN, null)
    }

    /**
     * Saves the authenticated user's role string.
     */
    fun saveUserRole(role: String?) {
        prefs.edit().putString(KEY_USER_ROLE, role).apply()
    }

    /**
     * Retrieves the authenticated user's role string.
     */
    fun getUserRole(): String? {
        return prefs.getString(KEY_USER_ROLE, null)
    }

    /**
     * Checks if the currently authenticated user possesses admin privileges.
     * Roles in the database can be comma-separated (e.g., "admin,ordertaker,salesperson").
     * Also accepts "administrator" and semicolon/whitespace delimiters to avoid false negatives.
     */
    fun isAdmin(): Boolean {
        val role = getUserRole() ?: return false
        return role.split(",", ";", "|").any { token ->
            val normalized = token.trim()
            normalized.equals("admin", ignoreCase = true) ||
                normalized.equals("administrator", ignoreCase = true)
        }
    }

    /**
     * Clears the authentication token and stored user role (e.g., on logout).
     */
    fun clearToken() {
        prefs.edit()
            .remove(KEY_TOKEN)
            .remove(KEY_USER_ROLE)
            .apply()
    }
}
