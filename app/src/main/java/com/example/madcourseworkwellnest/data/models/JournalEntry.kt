// In package com.example.madcourseworkwellnest.data.models
package com.example.madcourseworkwellnest.data.models

import com.google.firebase.Timestamp

data class JournalEntry(
    val id: String = "",
    val userId: String = "",
    val date: String = "", // Make sure this is present and used
    val title: String = "",
    val content: String = "",
    val emotion: String = "", // e.g., "HAPPY", "NEUTRAL"
    val timestamp: Timestamp = Timestamp.now()
){
    fun toMap(): Map<String, Any> {
        return mapOf(
            "userId" to userId,
            "date" to date,
            "title" to title,
            "content" to content,
            "emotion" to emotion,
            "timestamp" to timestamp
        )
    }
}

