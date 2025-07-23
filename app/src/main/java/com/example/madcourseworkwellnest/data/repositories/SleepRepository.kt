package com.example.madcourseworkwellnest.data.repos // Adjust to your package structure

import android.util.Log
import com.example.madcourseworkwellnest.data.models.SleepMetrics
import com.example.madcourseworkwellnest.data.models.SleepRecord
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlin.math.roundToInt

class SleepRepository(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore
) {

    private val TAG = "SleepRepository"

    /**
     * Logs a new sleep record for the current user in their 'sleepLog' sub-collection.
     */
    fun logSleep(
        bedTime: Timestamp,
        wakeTime: Timestamp,
        sleepQuality: Int,
        notes: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            onFailure(IllegalStateException("User not logged in."))
            return
        }

        val userSleepLogCollection = db.collection("users").document(userId).collection("sleepLog")
        val newDocRef = userSleepLogCollection.document()

        val sleepRecord = SleepRecord(
            id = newDocRef.id,
            bedTime = bedTime,
            wakeTime = wakeTime,
            sleepQuality = sleepQuality,
            notes = notes,
            logDate = Timestamp.now()
        )

        newDocRef.set(sleepRecord.toMap())
            .addOnSuccessListener {
                Log.d(TAG, "Sleep record successfully logged for user: $userId")
                onSuccess()
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error logging sleep record: ${e.message}", e)
                onFailure(e)
            }
    }

    /**
     * Fetches the most recent sleep record for the current user.
     * This is typically used for displaying "Last Night Sleep" on the dashboard.
     */
    fun getLastNightSleep(
        onSuccess: (SleepRecord?) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            onFailure(IllegalStateException("User not logged in."))
            return
        }

        db.collection("users").document(userId).collection("sleepLog")
            .orderBy("logDate", Query.Direction.DESCENDING) // Order by log date to get most recent
            .limit(1)
            .get()
            .addOnSuccessListener { querySnapshot ->
                val lastSleep = querySnapshot.documents.firstOrNull()?.toObject(SleepRecord::class.java)
                onSuccess(lastSleep)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error fetching last night's sleep: ${e.message}", e)
                onFailure(e)
            }
    }

    /**
     * Fetches a list of recent sleep records for the current user, ordered by log date.
     * The 'limit' parameter controls how many records are fetched (defaulting to 30 for metric calculation).
     */
    fun getRecentSleepRecords(
        limit: Long = 30, // Default to 30 records for metric calculation
        onSuccess: (List<SleepRecord>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            onFailure(IllegalStateException("User not logged in."))
            return
        }

        db.collection("users").document(userId).collection("sleepLog")
            .orderBy("logDate", Query.Direction.DESCENDING)
            .limit(limit)
            .get()
            .addOnSuccessListener { querySnapshot ->
                val sleepRecords = querySnapshot.documents.mapNotNull { it.toObject(SleepRecord::class.java) }
                onSuccess(sleepRecords)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error fetching recent sleep records: ${e.message}", e)
                onFailure(e)
            }
    }

    /**
     * Calculates and returns sleep metrics (average sleep duration, goal hit percentage, average sleep quality)
     * for the current user based on recent sleep records.
     * The `sleepGoalHours` should ideally be fetched from the user's profile or settings.
     */
    fun getSleepMetrics(
        sleepGoalHours: Double = 7.0, // Default goal, consider fetching from User model if available
        onSuccess: (SleepMetrics) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        getRecentSleepRecords(
            limit = 30, // Using 30 records for metrics, adjust as needed
            onSuccess = { recentSleeps ->
                if (recentSleeps.isEmpty()) {
                    onSuccess(SleepMetrics()) // Return default metrics if no data
                    return@getRecentSleepRecords
                }

                val totalDuration = recentSleeps.sumOf { it.durationHours }
                val avgSleep = if (recentSleeps.isNotEmpty()) totalDuration / recentSleeps.size else 0.0

                val goalHitCount = recentSleeps.count { it.durationHours >= sleepGoalHours }
                val goalHitPercentage = if (recentSleeps.isNotEmpty())
                    (goalHitCount.toDouble() / recentSleeps.size * 100).roundToInt()
                else 0

                val totalQuality = recentSleeps.sumOf { it.sleepQuality }
                val avgQuality = if (recentSleeps.isNotEmpty()) totalQuality.toDouble() / recentSleeps.size else 0.0

                onSuccess(SleepMetrics(avgSleep, goalHitPercentage, avgQuality))
            },
            onFailure = { e ->
                onFailure(e)
            }
        )
    }

    /**
     * Updates an existing sleep record for the current user.
     * This requires the `SleepRecord` object to have its `id` field populated.
     */
    fun updateSleepRecord(
        sleepRecord: SleepRecord,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            onFailure(IllegalStateException("User not logged in."))
            return
        }
        if (sleepRecord.id.isBlank()) {
            onFailure(IllegalArgumentException("SleepRecord ID cannot be blank for update."))
            return
        }

        db.collection("users").document(userId).collection("sleepLog").document(sleepRecord.id)
            .set(sleepRecord.toMap()) // Use set() to replace or update the document
            .addOnSuccessListener {
                Log.d(TAG, "Sleep record ${sleepRecord.id} successfully updated.")
                onSuccess()
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error updating sleep record ${sleepRecord.id}: ${e.message}", e)
                onFailure(e)
            }
    }

    /**
     * Deletes a specific sleep record for the current user.
     */
    fun deleteSleepRecord(
        sleepRecordId: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            onFailure(IllegalStateException("User not logged in."))
            return
        }

        db.collection("users").document(userId).collection("sleepLog").document(sleepRecordId)
            .delete()
            .addOnSuccessListener {
                Log.d(TAG, "Sleep record $sleepRecordId successfully deleted.")
                onSuccess()
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error deleting sleep record $sleepRecordId: ${e.message}", e)
                onFailure(e)
            }
    }
}