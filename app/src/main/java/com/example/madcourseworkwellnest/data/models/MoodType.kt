package com.example.madcourseworkwellnest.data.models

import java.util.Locale // Import Locale for .uppercase()

enum class MoodType {
    HAPPY, NEUTRAL, SAD, ANGRY, NONE; // Ensure NONE is always the last, or handled as default

    // Helper to get string value for storage in Firestore (e.g., "HAPPY")
    // This is what MoodType.HAPPY.name would produce directly
    fun toFirestoreString(): String {
        return this.name // Returns "HAPPY", "NEUTRAL", etc.
    }

    companion object {
        // Helper to get enum from string value stored in Firestore (e.g., "HAPPY")
        fun fromFirestoreString(value: String?): MoodType? {
            return try {
                // Convert the incoming value to uppercase to match enum names
                value?.let { MoodType.valueOf(it.uppercase(Locale.ROOT)) }
            } catch (e: IllegalArgumentException) {
                // If the string doesn't match any enum constant (e.g., it's null, empty, or garbage)
                null // Return null, then the ViewModel can default to NONE
            }
        }
    }
}