package com.example.madcourseworkwellnest.data.repositories

import android.util.Log
import com.example.madcourseworkwellnest.data.models.JournalEntry
import com.example.madcourseworkwellnest.data.models.MoodType
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId // Use ZoneId for converting Timestamp to LocalDate

class JournalRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {

    private val TAG = "JournalRepository"
    private val journalCollectionRef = firestore.collection("journal_entries")

    private fun getCurrentUserId(): String? = auth.currentUser?.uid

    /**
     * Fetches journal entries for a specific month from Firestore.
     * @param yearMonth The YearMonth to fetch entries for.
     * @return A list of JournalEntry objects.
     */
    suspend fun getJournalEntriesForMonth(yearMonth: YearMonth): List<JournalEntry> {
        val userId = getCurrentUserId()
        if (userId.isNullOrEmpty()) {
            Log.w(TAG, "getJournalEntriesForMonth: No user logged in.")
            return emptyList()
        }

        // Calculate start and end Timestamps for the given month
        val startOfMonth = yearMonth.atDay(1)
            .atStartOfDay(ZoneId.systemDefault()) // Use systemDefault for local user time
            .toInstant()
            .let { Timestamp(it.epochSecond, it.nano) } // Convert to Firebase Timestamp

        val endOfMonth = yearMonth.atEndOfMonth()
            .plusDays(1) // Go to the first day of next month
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .let { Timestamp(it.epochSecond, it.nano) } // Convert to Firebase Timestamp


        return try {
            val querySnapshot = journalCollectionRef
                .whereEqualTo("userId", userId)
                .whereGreaterThanOrEqualTo("timestamp", startOfMonth)
                .whereLessThan("timestamp", endOfMonth)
                .orderBy("timestamp") // Order by timestamp to get them in chronological order
                .get()
                .await() // Await the result of the Firestore query

            querySnapshot.documents.mapNotNull { document ->
                // Firestore can directly convert to data class if field names match
                val entry = document.toObject(JournalEntry::class.java)
                entry?.copy(id = document.id) // Ensure ID is set from document.id
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching journal entries for month $yearMonth: ${e.message}", e)
            emptyList()
        }
    }

    /**
     * Fetches a specific journal entry by its ID.
     * @param entryId The ID of the journal entry.
     * @return The JournalEntry object or null if not found.
     */
    suspend fun getJournalEntryById(entryId: String): JournalEntry? {
        val userId = getCurrentUserId()
        if (userId.isNullOrEmpty()) {
            Log.w(TAG, "getJournalEntryById: No user logged in.")
            return null
        }

        return try {
            val documentSnapshot = journalCollectionRef.document(entryId)
                .get()
                .await()

            documentSnapshot.toObject(JournalEntry::class.java)?.copy(id = documentSnapshot.id)
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching journal entry with ID $entryId: ${e.message}", e)
            null
        }
    }

    /**
     * Fetches the total number of journal entries for the current year for the logged-in user.
     * This is a more involved query as Firestore queries are limited to range on a single field.
     * A more performant approach for large datasets might be to store a counter in a user document.
     * For now, we'll fetch all and filter client-side.
     * For very large datasets, consider cloud functions or denormalization.
     */
    suspend fun getTotalJournalsForYear(year: Int): Int {
        val userId = getCurrentUserId()
        if (userId.isNullOrEmpty()) {
            Log.w(TAG, "getTotalJournalsForYear: No user logged in.")
            return 0
        }

        // For simplicity, we'll fetch all entries for the user and filter by year.
        // In a real app, if you only need the count, this might be inefficient.
        // A better approach might involve a Cloud Function or maintaining a counter
        // in a separate document (e.g., user document).
        return try {
            val querySnapshot = journalCollectionRef
                .whereEqualTo("userId", userId)
                .get()
                .await()

            querySnapshot.documents.count { document ->
                val timestamp = document.getTimestamp("timestamp")
                val localDate = timestamp?.toDate()?.toInstant()?.atZone(ZoneId.systemDefault())?.toLocalDate()
                localDate?.year == year
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error calculating total journals for year $year: ${e.message}", e)
            0
        }
    }
}