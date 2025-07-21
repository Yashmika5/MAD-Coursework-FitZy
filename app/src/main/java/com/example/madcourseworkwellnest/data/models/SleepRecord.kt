package com.example.madcourseworkwellnest.data.models

import com.google.firebase.Timestamp
import java.util.concurrent.TimeUnit

data class SleepRecord(
    val id: String = "", // Unique ID for each sleep record (Firestore document ID)
    val bedTime: Timestamp? = null, // When the user went to bed
    val wakeTime: Timestamp? = null, // When the user woke up
    var durationHours: Double = 0.0, // Calculated sleep duration in hours
    val sleepQuality: Int = 0, // Rating from 1 to 5 (or any defined scale)
    val notes: String = "", // Optional notes about the sleep
    val logDate: Timestamp = Timestamp.now() // When this record was logged (often end of sleep or entry date)
) {
    // Secondary constructor to calculate duration based on bed and wake times
    constructor(
        id: String,
        bedTime: Timestamp,
        wakeTime: Timestamp,
        sleepQuality: Int,
        notes: String,
        logDate: Timestamp = Timestamp.now()
    ) : this(id, bedTime, wakeTime, 0.0, sleepQuality, notes, logDate) {
        this.durationHours = calculateDuration(bedTime, wakeTime)
    }

    private fun calculateDuration(bedTime: Timestamp?, wakeTime: Timestamp?): Double {
        if (bedTime == null || wakeTime == null) return 0.0
        val bedTimeMillis = bedTime.toDate().time
        val wakeTimeMillis = wakeTime.toDate().time

        // Handle cases where wake time is on the next day (e.g., bed 10 PM, wake 6 AM)
        val durationMillis = if (wakeTimeMillis >= bedTimeMillis) {
            wakeTimeMillis - bedTimeMillis
        } else {
            // If wake time is earlier than bed time, assume it's on the next day
            (wakeTimeMillis + TimeUnit.DAYS.toMillis(1)) - bedTimeMillis
        }
        return durationMillis / (1000.0 * 60.0 * 60.0) // Convert milliseconds to hours
    }

    // Convert SleepRecord object to a Map for Firestore storage
    fun toMap(): Map<String, Any?> {
        return mapOf(
            "id" to id,
            "bedTime" to bedTime,
            "wakeTime" to wakeTime,
            "durationHours" to durationHours,
            "sleepQuality" to sleepQuality,
            "notes" to notes,
            "logDate" to logDate
        )
    }
}

// Data class for displaying aggregated sleep metrics on the dashboard
data class SleepMetrics(
    val avgSleepHours: Double = 0.0,
    val goalHitPercentage: Int = 0,
    val avgSleepQuality: Double = 0.0
)