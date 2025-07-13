// com.example.madcourseworkwellnest.utils.SessionManager.kt (create this file)
package com.example.madcourseworkwellnest.utils

import android.content.Context
import android.content.SharedPreferences

class SessionManager(context: Context) {

    private val PREF_NAME = "WellNestAppPrefs"
    private val PRIVATE_MODE = Context.MODE_PRIVATE

    private val prefs: SharedPreferences = context.getSharedPreferences(PREF_NAME, PRIVATE_MODE)
    private val editor: SharedPreferences.Editor = prefs.edit()

    // Keys for storing data
    private val KEY_IS_LOGGED_IN = "isLoggedIn"
    private val KEY_REMEMBER_ME = "rememberMe"
    private val KEY_USER_ID = "userId" // Example: Store user ID or email

    // --- Methods to manage login state ---

    fun createLoginSession(userId: String, rememberMe: Boolean) {
        editor.putBoolean(KEY_IS_LOGGED_IN, true)
        editor.putString(KEY_USER_ID, userId)
        editor.putBoolean(KEY_REMEMBER_ME, rememberMe)
        editor.apply() // Apply asynchronously for better performance
    }

    fun isLoggedIn(): Boolean {
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false)
    }

    fun getRememberMeStatus(): Boolean {
        return prefs.getBoolean(KEY_REMEMBER_ME, false)
    }

    fun getUserId(): String? {
        return prefs.getString(KEY_USER_ID, null)
    }

    fun logoutUser() {
        editor.clear() // Clear all data in this SharedPreferences file
        editor.apply()
    }

    // You can add methods to store and retrieve other user-specific data if needed
}