package com.example.madcourseworkwellnest.ui.moodJournalHistory // <--- Corrected package for ViewModel

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.madcourseworkwellnest.data.models.JournalEntry
import com.example.madcourseworkwellnest.data.models.MoodType
import com.example.madcourseworkwellnest.data.repositories.JournalRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale // Ensure Locale is imported

class MoodJournalHistoryViewModel(
    private val repository: JournalRepository = JournalRepository()
) : ViewModel() {

    private val TAG = "MoodHistoryVM"

    private val _currentYearMonth = MutableLiveData(YearMonth.now())
    val currentYearMonth: LiveData<YearMonth> = _currentYearMonth

    private val _moodsForCalendar = MutableLiveData<Map<Int, MoodType>>()
    val moodsForCalendar: LiveData<Map<Int, MoodType>> = _moodsForCalendar

    private val _totalJournalsThisYear = MutableLiveData<Int>()
    val totalJournalsThisYear: LiveData<Int> = _totalJournalsThisYear

    init {
        // Initialize with the current month and fetch data
        _currentYearMonth.value?.let { yearMonth ->
            loadMoodsForMonth(yearMonth)
        }
        calculateTotalJournalsForCurrentYear() // Fetch total journals for the current year
    }

    // Call this to change the month (e.g., from DatePickerDialog)
    fun selectMonth(year: Int, month: Int) {
        val newYearMonth = YearMonth.of(year, month)
        if (newYearMonth != _currentYearMonth.value) {
            _currentYearMonth.value = newYearMonth
            loadMoodsForMonth(newYearMonth) // Load moods for the new month
            // Re-calculate total journals if the year changes
            if (newYearMonth.year != LocalDate.now().year) {
                calculateTotalJournalsForYear(newYearMonth.year)
            } else {
                calculateTotalJournalsForCurrentYear() // Recalculate for current year if still in same year
            }
        }
    }

    // Call this to fetch moods for the currently set month
    fun fetchMoodsForCurrentMonth() {
        _currentYearMonth.value?.let {
            loadMoodsForMonth(it)
        }
    }

    private fun loadMoodsForMonth(yearMonth: YearMonth) {
        viewModelScope.launch(Dispatchers.IO) { // Use Dispatchers.IO for network/database operations
            val userId = repository.getCurrentUserId() ?: run {
                //Log.e(TAG, "User ID is null. Cannot load moods for month.")
                _moodsForCalendar.postValue(emptyMap())
                return@launch
            }

           // Log.d(TAG, "Loading moods for month: $yearMonth for userId: $userId")

            // Corrected Flow collection
            repository.getJournalEntriesForMonth(userId, yearMonth)
                .collect { entries ->
                   // Log.d(TAG, "Received ${entries.size} entries from repository for $yearMonth.")
                    val dailyMoods = mutableMapOf<Int, MoodType>()
                    entries.forEach { entry ->
                        try {
                            val entryDate = LocalDate.parse(entry.date)
                            val day = entryDate.dayOfMonth
                            // Corrected: Use fromFirestoreString and default to NONE
                            val mood = MoodType.fromFirestoreString(entry.emotion) ?: MoodType.NONE

                          //  Log.d(TAG, "Processing entry: ID=${entry.id}, StoredDate='${entry.date}', ParsedDay=$day, StoredEmotion='${entry.emotion}', ParsedMood=$mood")

                            // This will overwrite if multiple entries exist for the same day (keeps the last one)
                            dailyMoods[day] = mood
                        } catch (e: Exception) {
                            Log.e(TAG, "Error parsing date or mood for entry ID: ${entry.id}, date: ${entry.date}, emotion: ${entry.emotion}", e)
                            // Attempt to add a NONE mood if date is parsable but mood isn't
                            try {
                                val entryDate = LocalDate.parse(entry.date)
                                dailyMoods[entryDate.dayOfMonth] = MoodType.NONE
                            } catch (dateParseError: Exception) {
                                Log.e(TAG, "Failed to parse date string for entry ${entry.id} during error handling: ${entry.date}")
                            }
                        }
                    }
                    Log.d(TAG, "Final dailyMoods map for $yearMonth: $dailyMoods")
                    _moodsForCalendar.postValue(dailyMoods)
                }
        }
    }

    // New method to fetch total journals for the current year
    fun calculateTotalJournalsForCurrentYear() {
        calculateTotalJournalsForYear(LocalDate.now().year)
    }

    private fun calculateTotalJournalsForYear(year: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val userId = repository.getCurrentUserId() ?: run {
                _totalJournalsThisYear.postValue(0)
               // Log.e(TAG, "User ID is null. Cannot calculate total journals.")
                return@launch
            }
            val count = repository.getTotalJournalsForYear(userId, year)
            _totalJournalsThisYear.postValue(count)
           // Log.d(TAG, "Total journals for $year: $count")
        }
    }
}