package com.example.madcourseworkwellnest.data.models
import com.google.firebase.Timestamp

data class MeditationSession(
    val userId: String = "",
    val durationMinutes: Int = 0,
    val timestamp: Timestamp = Timestamp.now(),
    val dayCount: Int = 0 // To track "Day 1", "Day 2", etc.
) {
    fun toMap(): Map<String, Any> {
        return hashMapOf(
            "userId" to userId,
            "durationMinutes" to durationMinutes,
            "timestamp" to timestamp,
            "dayCount" to dayCount
        )
    }
}