package com.example.madcourseworkwellnest.data.models

import com.google.firebase.Timestamp
import com.google.firebase.firestore.PropertyName

data class User(
    val uid: String = "",
    val email: String = "",
    val name: String = "",
    val profilePicUrl: String = "https://upload.wikimedia.org/wikipedia/commons/a/ac/Default_pfp.jpg",
    val currentMood: String = "Neutral",
    val notificationCount: Int = 0,
    val stepsGoal: Int = 10000,
    val waterGoal: Int = 2000, // in ml
    val heightCm: Int = 0,
    val weightKg: Int = 0,
    val phoneNumber: String = "",
    val gender: String = "", // Add the gender field here
    val isEmailVerified: Boolean = false,
    val registrationDate: Timestamp? = null
) {
    // Firestore will automatically serialize this class, but you can add custom methods if needed.
    // For example, if you need to convert the data into a map to save or fetch.

    fun toMap(): Map<String, Any?> {
        return mapOf(
            "uid" to uid,
            "email" to email,
            "name" to name,
            "profilePicUrl" to profilePicUrl,
            "currentMood" to currentMood,
            "notificationCount" to notificationCount,
            "stepsGoal" to stepsGoal,
            "waterGoal" to waterGoal,
            "heightCm" to heightCm,
            "weightKg" to weightKg,
            "phoneNumber" to phoneNumber,
            "gender" to gender, // Include gender in the map representation
            "isEmailVerified" to isEmailVerified,
            "registrationDate" to registrationDate
        )
    }
}