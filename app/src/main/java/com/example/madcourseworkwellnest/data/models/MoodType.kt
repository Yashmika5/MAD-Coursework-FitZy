package com.example.madcourseworkwellnest.data.models

enum class MoodType {
    HAPPY, NEUTRAL, SAD, ANGRY; // Match your string values

    // Optional: Helper to get string value from enum
    fun asString(): String {
        return when (this) {
            HAPPY -> "Happy"
            NEUTRAL -> "Neutral"
            SAD -> "Sad"
            ANGRY -> "Angry"
            // Add other moods if you expand
        }
    }

    companion object {
        // Optional: Helper to get enum from string value
        fun fromString(value: String?): MoodType? {
            return when (value) {
                "Happy" -> HAPPY
                "Neutral" -> NEUTRAL
                "Sad" -> SAD
                "Angry" -> ANGRY
                else -> null
            }
        }
    }
}