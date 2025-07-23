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
    val gender: String = "",
    val isEmailVerified: Boolean = false,
    val registrationDate: Timestamp? = null,
    val currentSteps: Int = 0, // Added field for current daily steps
    val lastStepsResetDate: Timestamp? = null, // Added field to track when steps were last reset
    // CORRECTED: Ensure commas separate all properties
    var burnedCalories: Int = 0,
    var distanceKm: Double = 0.0,
    var activeMinutes: Int = 0
) {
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
            "gender" to gender,
            "isEmailVerified" to isEmailVerified,
            "registrationDate" to registrationDate,
            "currentSteps" to currentSteps,
            "lastStepsResetDate" to lastStepsResetDate,
            // NEW: Add the new fields to the map for Firestore serialization
            "burnedCalories" to burnedCalories,
            "distanceKm" to distanceKm,
            "activeMinutes" to activeMinutes
        )
    }
}