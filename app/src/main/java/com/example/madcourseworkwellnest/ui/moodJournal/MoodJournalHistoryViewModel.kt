package com.example.madcourseworkwellnest.ui.moodJournal

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.madcourseworkwellnest.data.models.JournalEntry
import com.example.madcourseworkwellnest.data.models.MoodType
import com.example.madcourseworkwellnest.data.repositories.JournalRepository // Import your new repository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class MoodJournalHistoryViewModel(
    private val repository: JournalRepository = JournalRepository() // Use the Firebase-backed repository
) : ViewModel() {

    private val TAG = "MoodHistoryViewModel"

    private val _currentYearMonth = MutableLiveData(YearMonth.now())
    val currentYearMonth: LiveData<YearMonth> = _currentYearMonth

    // Maps day of month to its mood type (e.g., 1 -> MoodType.HAPPY, 15 -> MoodType.SAD)
    private val _moodsForCalendar = MutableLiveData<Map<Int, MoodType>>()
    val moodsForCalendar: LiveData<Map<Int, MoodType>> = _moodsForCalendar

    private val _totalJournalsThisYear = MutableLiveData<Int>()
    val totalJournalsThisYear: LiveData<Int> = _totalJournalsThisYear

    init {
        // Load initial data for the current month and year
        _currentYearMonth.value?.let { yearMonth ->
            loadMoodsForMonth(yearMonth)
        }
        calculateTotalJournalsThisYear(LocalDate.now().year)
    }

    fun selectMonth(year: Int, month: Int) {
        val newYearMonth = YearMonth.of(year, month)
        if (newYearMonth != _currentYearMonth.value) {
            _currentYearMonth.value = newYearMonth
            loadMoodsForMonth(newYearMonth)
            // Re-calculate total journals if the year changes (though this might be slow for large datasets)
            if (newYearMonth.year != LocalDate.now().year) {
                calculateTotalJournalsThisYear(newYearMonth.year)
            } else {
                calculateTotalJournalsThisYear(LocalDate.now().year)
            }
        }
    }

    private fun loadMoodsForMonth(yearMonth: YearMonth) {
        viewModelScope.launch(Dispatchers.IO) {
            val entries = repository.getJournalEntriesForMonth(yearMonth)
            val moodMap = entries.associate {
                it.timestamp.toDate().toInstant().atZone(ZoneId.systemDefault()).toLocalDate().dayOfMonth to (MoodType.fromString(it.emotion) ?: MoodType.NEUTRAL)
            }
            _moodsForCalendar.postValue(moodMap)
            Log.d(TAG, "Loaded moods for ${yearMonth.month}: $moodMap")
        }
    }

    private fun calculateTotalJournalsThisYear(year: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val count = repository.getTotalJournalsForYear(year)
            _totalJournalsThisYear.postValue(count)
            Log.d(TAG, "Total journals for $year: $count")
        }
    }

    // Function to retrieve a specific journal entry ID when a mood icon is clicked
    fun getJournalEntryIdForDay(dayOfMonth: Int): String? {
        val selectedDate = LocalDate.of(
            _currentYearMonth.value!!.year,
            _currentYearMonth.value!!.month,
            dayOfMonth
        )
        // This would require a more specific query in the repository
        // For simplicity, we'll try to find it from the currently loaded moods.
        // A direct query by date is better for a real app, as done in NewJournalActivity.
        // However, NewJournalActivity loads by today's date, not a specific historic date.
        // To properly pass an existing entry to NewJournalActivity, you might need to query by date.
        // For now, we can iterate over the _moodsForCalendar to find a matching entry ID from the repository
        // (but repository doesn't have get by date for a specific ID, only month).
        // Let's rely on NewJournalActivity's existing "loadTodayJournalEntry" logic if no ID is passed.

        // **IMPORTANT:** The JournalEntry data class does not have LocalDate, only Timestamp.
        // The repository should return JournalEntry, and the caller (here) should convert.
        // The previous `getJournalEntryByDate` in the simulated repository is not directly available in FirebaseJournalRepository.
        // The current implementation of `NewJournalActivity` loads "today's" entry.
        // To edit a specific past entry, you need to pass its ID to `NewJournalActivity`.
        // Let's assume you'll modify `NewJournalActivity` to accept an `entryId` intent extra.

        // This method will actually return null here,
        // and MoodJournalHistoryActivity will just pass the date for a new entry.
        // If you want to load a specific historical entry for editing, you'll need
        // to adapt NewJournalActivity to take an entry ID from the intent.

        val entry = _moodsForCalendar.value?.entries?.find {
            it.key == dayOfMonth // Found mood for this day
        }
        // This is a placeholder; you'd need a more robust way to get the *ID* of the entry for that day
        // from the repository, if `NewJournalActivity` is to load a specific existing entry by ID.
        // For now, we'll just pass the date, and NewJournalActivity will check for today's entry.
        return null // Indicates no specific ID found via this simplified method
    }
}