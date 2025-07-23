package com.example.madcourseworkwellnest.data.repositories

import android.util.Log
import com.example.madcourseworkwellnest.data.models.JournalEntry
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.YearMonth

class JournalRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {

    private val TAG = "JournalRepository" // Make sure this TAG is defined

    private val journalCollectionRef = firestore.collection("journal_entries")

    fun getCurrentUserId(): String? = auth.currentUser?.uid

    fun getJournalEntriesForMonth(userId: String, yearMonth: YearMonth): Flow<List<JournalEntry>> = callbackFlow {
        val startOfMonth = LocalDate.of(yearMonth.year, yearMonth.month, 1).toString()
        val endOfMonth = yearMonth.atEndOfMonth().toString()

        //Log.d(TAG, "Querying entries for userId: $userId, date range: $startOfMonth to $endOfMonth") // New log

        val query = journalCollectionRef
            .whereEqualTo("userId", userId)
            .whereGreaterThanOrEqualTo("date", startOfMonth)
            .whereLessThanOrEqualTo("date", endOfMonth)
            .orderBy("date")

        try {
            val querySnapshot = query.get().await()
           // Log.d(TAG, "Firestore query returned ${querySnapshot.size()} documents.") // New log

            val entries = querySnapshot.documents.mapNotNull { document ->
                val entry = document.toObject(JournalEntry::class.java)
                if (entry == null) {
                    Log.w(TAG, "Failed to deserialize document ${document.id} to JournalEntry. Raw data: ${document.data}") // New log for deserialization issues
                }
                entry?.copy(id = document.id) // Ensure JournalEntry has 'id: String?' property
            }
            //Log.d(TAG, "Successfully deserialized ${entries.size} valid JournalEntry objects.") // New log
            send(entries)
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching journal entries for month $yearMonth: ${e.message}", e)
            send(emptyList())
        }

        awaitClose { /* No listener to remove for one-time get() */ }
    }

    suspend fun getTotalJournalsForYear(userId: String, year: Int): Int {
        val startOfYear = LocalDate.of(year, 1, 1).toString()
        val endOfYear = LocalDate.of(year, 12, 31).toString()

        return try {
            val querySnapshot = journalCollectionRef
                .whereEqualTo("userId", userId)
                .whereGreaterThanOrEqualTo("date", startOfYear)
                .whereLessThanOrEqualTo("date", endOfYear)
                .get()
                .await()
            querySnapshot.size()
        } catch (e: Exception) {
            Log.e(TAG, "Error calculating total journals for year $year: ${e.message}", e)
            0
        }
    }
}