// In package com.example.madcourseworkwellnest.data.models
package com.example.madcourseworkwellnest.data.models

import com.google.firebase.Timestamp

data class JournalEntry(
    val id: String = "", // Unique ID for the journal entry (will be set by Firestore)
    val userId: String = "", // ID of the user who created the entry
    val title: String = "",
    val content: String = "",
    val emotion: String = "", // e.g., "Happy", "Neutral", "Sad", "Angry" - remains String as per your existing code
    val timestamp: Timestamp = Timestamp.now() // Default to current timestamp
){
    // You can add a toMap() method if you prefer to explicitly convert
    // to a Map for Firestore, though Firestore often handles data classes directly.
    fun toMap(): Map<String, Any> {
        return mapOf(
            "userId" to userId,
            "title" to title,
            "content" to content,
            "emotion" to emotion,
            "timestamp" to timestamp
        )
    }
}