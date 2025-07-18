package com.example.madcourseworkwellnest.ui.moodJournal

import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.madcourseworkwellnest.R
import com.example.madcourseworkwellnest.data.models.MoodType // Import your MoodType enum
import com.example.madcourseworkwellnest.databinding.ActivityMoodJournalHistoryBinding
import com.example.madcourseworkwellnest.ui.journalentry.NewJournalActivity // Your existing NewJournalActivity
import com.google.firebase.FirebaseApp // Required for Firebase initialization
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

class MoodJournalHistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMoodJournalHistoryBinding
    // Use by viewModels() for ViewModel setup
    private val viewModel: MoodJournalHistoryViewModel by viewModels()

    private val TAG = "MoodHistoryActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Ensure Firebase is initialized (though usually done in Application class)
        FirebaseApp.initializeApp(this)

        binding = ActivityMoodJournalHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        supportActionBar?.hide() // Hide action bar

        setupUI()
        observeViewModel()
    }

    private fun setupUI() {
        binding.btnBack.setOnClickListener {
            // Assuming HomeContainerActivity is your main dashboard
            startActivity(Intent(this, HomeContainerActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right)
            finish()
        }

        binding.monthSelector.setOnClickListener { // Use your month_selector LinearLayout
            showMonthYearPickerDialog()
        }

        // Add listeners for bottom navigation and FAB if they are part of this activity's layout
        // (Your provided XML doesn't include the bottom nav or FAB in the current fragment structure)
        // If they are in the parent Activity (e.g., HomeContainerActivity), they should be handled there.
        // If they are part of this layout, add listeners like:
        // binding.fabMoodLog.setOnClickListener {
        //     startActivity(Intent(this, NewJournalActivity::class.java))
        // }
    }

    private fun observeViewModel() {
        viewModel.currentYearMonth.observe(this) { yearMonth ->
            binding.tvSelectedMonth.text = yearMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
            // Call populateCalendarGrid whenever the month changes
            populateCalendarGrid(yearMonth)
        }

        viewModel.moodsForCalendar.observe(this) { moodsMap ->
            // Re-populate the grid when new mood data is available for the current month
            viewModel.currentYearMonth.value?.let { currentMonth ->
                populateCalendarGrid(currentMonth, moodsMap)
            }
        }

        viewModel.totalJournalsThisYear.observe(this) { count ->
            val currentYear = LocalDate.now().year
            binding.tvProgressCounter.text = "$count/365" // Assuming 365 is the max for a year
            binding.tvProgressSubtitle.text = "Journals in $currentYear. Keep it Up!"
        }
    }

    private fun showMonthYearPickerDialog() {
        val currentYearMonth = viewModel.currentYearMonth.value ?: YearMonth.now()

        val picker = DatePickerDialog(
            this,
            { _, year, monthOfYear, _ ->
                // monthOfYear is 0-indexed (Jan=0, Dec=11)
                viewModel.selectMonth(year, monthOfYear + 1)
            },
            currentYearMonth.year,
            currentYearMonth.monthValue - 1, // Month in DatePickerDialog is 0-indexed
            1 // Day doesn't matter as we only care about month/year
        )

        // Hide day picker in the DatePickerDialog to only allow month/year selection
        picker.datePicker.findViewById<View>(resources.getIdentifier("day", "id", "android"))?.visibility = View.GONE
        picker.show()
    }

    // Overloaded function to use the observed moodsMap
    private fun populateCalendarGrid(yearMonth: YearMonth, moodsMap: Map<Int, MoodType>? = viewModel.moodsForCalendar.value) {
        val calendarRootLayout = binding.contentCard.findViewById<LinearLayout>(R.id.calendar_grid_container) // This is the LinearLayout wrapping your rows of ImageViews
        calendarRootLayout.removeAllViews() // Clear all existing rows and headers

        val inflater = LayoutInflater.from(this)

        // Add Weekday Headers row (S M T W T F S)
        val weekdayHeaderLayout = inflater.inflate(R.layout.calendar_weekday_header_row, calendarRootLayout, false)
        calendarRootLayout.addView(weekdayHeaderLayout)

        val firstDayOfMonth = LocalDate.of(yearMonth.year, yearMonth.month, 1)
        val daysInMonth = yearMonth.lengthOfMonth()
        // Determine the offset for the first day of the month
        // Sunday is 1, Monday is 2, ..., Saturday is 7 in DayOfWeek enum.
        // We want Sunday to be the first column (index 0).
        val offset = if (firstDayOfMonth.dayOfWeek == DayOfWeek.SUNDAY) 0 else firstDayOfMonth.dayOfWeek.value

        var dayCounter = 1 // Tracks the actual day of the month
        var currentWeekLayout: LinearLayout? = null

        // Loop for max 6 weeks (42 cells) to cover all month layouts
        for (i in 0 until 42) { // 6 rows * 7 days
            if (i % 7 == 0) { // Start a new week row
                currentWeekLayout = LinearLayout(this).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                    orientation = LinearLayout.HORIZONTAL
                    weightSum = 7f // For even distribution of child cells
                    gravity = LinearLayout.GRAVITY_CENTER
                    val marginBottom = resources.getDimensionPixelSize(R.dimen.calendar_row_margin_bottom)
                    (layoutParams as LinearLayout.LayoutParams).bottomMargin = marginBottom
                }
                calendarRootLayout.addView(currentWeekLayout)
            }

            val dayCell = inflater.inflate(R.layout.calendar_day_mood_cell, currentWeekLayout, false) as LinearLayout
            val moodIcon = dayCell.findViewById<ImageView>(R.id.iv_mood_icon)
            // If you want day numbers, uncomment and link:
            // val dayNumberTv = dayCell.findViewById<TextView>(R.id.tv_day_number)

            // Fill leading empty cells or cells after the last day of the month
            if (i < offset || dayCounter > daysInMonth) {
                // Empty cell
                moodIcon.visibility = View.INVISIBLE // Hide the ImageView
                // dayNumberTv?.visibility = View.INVISIBLE
                dayCell.isClickable = false // Make empty cells not clickable
                dayCell.isFocusable = false
            } else {
                // Valid day of the month
                val dayOfMonth = dayCounter
                val moodType = moodsMap?.get(dayOfMonth) // Get mood from the map
                Log.d(TAG, "Day $dayOfMonth: Mood = $moodType")

                moodIcon.setImageResource(getMoodIconRes(moodType))
                moodIcon.visibility = View.VISIBLE
                // dayNumberTv?.text = dayOfMonth.toString() // Set day number if used
                // dayNumberTv?.visibility = View.VISIBLE

                // Set click listener for the day cell
                dayCell.setOnClickListener {
                    Log.d(TAG, "Clicked on day: $dayOfMonth")
                    // Start NewJournalActivity for this specific date
                    val intent = Intent(this, NewJournalActivity::class.java).apply {
                        // Pass the selected date for the NewJournalActivity to potentially load it
                        val selectedDate = LocalDate.of(yearMonth.year, yearMonth.month, dayOfMonth)
                        putExtra("SELECTED_DATE", selectedDate.toString()) // Format as YYYY-MM-DD string
                        // You could also pass an existing JournalEntry ID if you fetch it here,
                        // but NewJournalActivity's `loadTodayJournalEntry` logic is based on current day.
                        // If you want to load a specific historical entry, NewJournalActivity needs to be adapted.
                    }
                    startActivity(intent)
                }
                dayCounter++ // Increment for the next day
            }
            currentWeekLayout?.addView(dayCell)
        }
    }

    private fun getMoodIconRes(moodType: MoodType?): Int {
        return when (moodType) {
            MoodType.HAPPY -> R.drawable.happyface_ic // Match your drawable names
            MoodType.NEUTRAL -> R.drawable.neutralface_ic // Assuming you have these drawables
            MoodType.SAD -> R.drawable.sadface_ic
            MoodType.ANGRY -> R.drawable.angryface_ic // Assuming you have these drawables
            else -> 0 // Return 0 or a placeholder if no mood/entry
        }
    }

    override fun onBackPressed() {
        super.onBackPressed()
        // If pressing back, go to HomeContainerActivity
        startActivity(Intent(this, HomeContainerActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        })
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right)
        finish()
    }
}