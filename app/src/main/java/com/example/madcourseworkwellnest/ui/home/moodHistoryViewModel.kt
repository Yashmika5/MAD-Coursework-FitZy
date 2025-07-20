package com.example.madcourseworkwellnest.ui.home

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.madcourseworkwellnest.R
import com.example.madcourseworkwellnest.data.models.JournalEntry
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MoodHistoryViewModel : ViewModel() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val _last7DaysMoods = MutableLiveData<List<JournalEntry>>()
    val last7DaysMoods: LiveData<List<JournalEntry>> = _last7DaysMoods

    init {
        fetchLast7DaysMoods()
    }

    fun fetchLast7DaysMoods() {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            _last7DaysMoods.postValue(emptyList())
            return
        }

        val userId = currentUser.uid

        val calendar = Calendar.getInstance()
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val datesToFetch = mutableListOf<String>()
        for (i in 0 until 7) {
            calendar.time = Date()
            calendar.add(Calendar.DAY_OF_YEAR, -i)
            val formattedDate = dateFormat.format(calendar.time)
            datesToFetch.add(formattedDate)
        }
        datesToFetch.reverse()

        viewModelScope.launch {
            try {
                // Fetch entries where the 'userId' matches AND the 'date' field is one of the last 7 generated dates
                val querySnapshot = db.collection("journal_entries") // Corrected collection name
                    .whereEqualTo("userId", userId)
                    .whereIn("date", datesToFetch)
                    .get()
                    .await()

                val entries = querySnapshot.documents.mapNotNull { document ->
                    document.toObject(JournalEntry::class.java)?.apply {
                        if (this.id.isEmpty()) {
                            this.id = document.id
                        }
                    }
                }

                // Sort by date ascending to display oldest first in the history
                val sortedEntries = entries.sortedBy { it.date }
                _last7DaysMoods.postValue(sortedEntries)

            } catch (e: Exception) {
                // Keep error logging for debugging
                Log.e("MoodHistoryViewModel", "Error fetching mood history: ${e.message}", e)
                _last7DaysMoods.postValue(emptyList())
            }
        }
    }

    fun getMoodEmojiDrawable(mood: String?): Int {
        val normalizedMood = mood?.uppercase(Locale.ROOT)
        return when (normalizedMood) {
            "HAPPY" -> R.drawable.happyface_ic
            "NEUTRAL" -> R.drawable.neutralface_ic
            "SAD" -> R.drawable.sadface_ic
            "ANGRY" -> R.drawable.angryface_ic
            else -> {
                // Keep warning for unknown mood values, as it indicates potential data issues
                Log.w("MoodHistoryViewModel", "Unknown or null mood value: '$mood'. Defaulting to R.drawable.dottedface.")
                R.drawable.dottedface
            }
        }
    }

    fun formatDateToDayOfWeek(dateString: String?): String {
        if (dateString.isNullOrEmpty()) {
            return ""
        }
        return try {
            val format = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val date = format.parse(dateString)
            val dayFormat = SimpleDateFormat("EEE", Locale.getDefault())
            date?.let {
                dayFormat.format(it)
            } ?: ""
        } catch (e: Exception) {
            // Keep error logging for debugging
            Log.e("MoodHistoryViewModel", "Error formatting date '$dateString': ${e.message}", e)
            ""
        }
    }
}