package com.example.madcourseworkwellnest.utils

import com.example.madcourseworkwellnest.data.models.User

object CurrentUser {
    var user: User? = null

    fun updateUser(userData: User) {
        this.user = userData
    }

    fun clearUser() {
        this.user = null
    }

    fun isLoggedIn(): Boolean {
        return user != null
    }
}