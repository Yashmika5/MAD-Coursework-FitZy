package com.example.madcourseworkwellnest.ui.moodJournal

import android.app.AlertDialog // Import AlertDialog
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter // Import ArrayAdapter
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.madcourseworkwellnest.R
import com.example.madcourseworkwellnest.data.models.MoodType
import com.example.madcourseworkwellnest.ui.moodJournal.NewJournalActivity
import com.example.madcourseworkwellnest.HomeContainerActivity
import com.example.madcourseworkwellnest.data.demo.JournalDemoData
import com.example.madcourseworkwellnest.ui.moodJournalHistory.MoodJournalHistoryViewModel
import com.google.firebase.FirebaseApp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

class MoodJournalHistoryActivity : AppCompatActivity() {

    private val viewModel: MoodJournalHistoryViewModel by viewModels()

    private lateinit var btnBack: ImageButton
    private lateinit var monthSelector: LinearLayout
    private lateinit var tvSelectedMonth: TextView
    private lateinit var tvProgressCounter: TextView
    private lateinit var tvProgressSubtitle: TextView
    private lateinit var calendarGridContainer: LinearLayout

    private val TAG = "MoodHistoryActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseApp.initializeApp(this)

        setContentView(R.layout.activity_moodjournals)

        btnBack = findViewById(R.id.btn_back)
        monthSelector = findViewById(R.id.month_selector)
        tvSelectedMonth = findViewById(R.id.tv_selected_month)
        tvProgressCounter = findViewById(R.id.tv_progress_counter)
        tvProgressSubtitle = findViewById(R.id.tv_progress_subtitle)
        calendarGridContainer = findViewById(R.id.calendar_grid_container)

        supportActionBar?.hide()
       // JournalDemoData.populateRealisticDemoJournalEntries()

        setupUI()
        observeViewModel()
    }

    private fun setupUI() {
        btnBack.setOnClickListener {
            startActivity(Intent(this, HomeContainerActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right)
            finish()
        }

        monthSelector.setOnClickListener {
            showMonthSelectionDialog() // Call the new method to show month list
        }
    }

    private fun observeViewModel() {
        viewModel.currentYearMonth.observe(this) { yearMonth ->
            tvSelectedMonth.text = yearMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
            populateCalendarGrid(yearMonth)
        }

        viewModel.moodsForCalendar.observe(this) { moodsMap ->
            viewModel.currentYearMonth.value?.let { currentMonth ->
                populateCalendarGrid(currentMonth, moodsMap)
            }
        }

        viewModel.totalJournalsThisYear.observe(this) { count ->
            val currentYear = LocalDate.now().year
            tvProgressCounter.text = "$count/365"
            tvProgressSubtitle.text = "Journals in $currentYear. Keep it Up!"
        }
    }

    // NEW METHOD: Show a dialog with 12 months for selection
    private fun showMonthSelectionDialog() {
        val months = (1..12).map { monthNum ->
            // Create a LocalDate for the current year and the given month number
            // Then get the full display name of the month
            LocalDate.of(LocalDate.now().year, monthNum, 1)
                .month
                .getDisplayName(TextStyle.FULL, Locale.getDefault())
        }.toTypedArray()

        val builder = AlertDialog.Builder(this)
        builder.setTitle("Select Month")

        builder.setItems(months) { dialog, which ->
            // 'which' is the 0-indexed position of the selected item
            // Add 1 to get the actual month number (1-12)
            val selectedMonthNumber = which + 1
            val currentYear = viewModel.currentYearMonth.value?.year ?: LocalDate.now().year
            viewModel.selectMonth(currentYear, selectedMonthNumber)
            dialog.dismiss()
        }
        builder.create().show()
    }

    private fun populateCalendarGrid(yearMonth: YearMonth, moodsMap: Map<Int, MoodType>? = viewModel.moodsForCalendar.value) {
        val calendarRootLayout = calendarGridContainer
        calendarRootLayout.removeAllViews()

        val inflater = LayoutInflater.from(this)

        // Add Weekday Headers row (S M T W T F S)
        val weekdayHeaderLayout = inflater.inflate(R.layout.calendar_weekday_header_row, calendarRootLayout, false)
        calendarRootLayout.addView(weekdayHeaderLayout)

        val firstDayOfMonth = LocalDate.of(yearMonth.year, yearMonth.month, 1)
        val daysInMonth = yearMonth.lengthOfMonth()
        val offset = if (firstDayOfMonth.dayOfWeek == DayOfWeek.SUNDAY) 0 else firstDayOfMonth.dayOfWeek.value

        var dayCounter = 1
        var currentWeekLayout: LinearLayout? = null

        for (i in 0 until 42) {
            if (i % 7 == 0) {
                currentWeekLayout = LinearLayout(this).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                    orientation = LinearLayout.HORIZONTAL
                    weightSum = 7f
                    gravity = Gravity.CENTER
                    val marginBottom = resources.getDimensionPixelSize(R.dimen.calendar_row_margin_bottom)
                    (layoutParams as LinearLayout.LayoutParams).bottomMargin = marginBottom
                }
                calendarRootLayout.addView(currentWeekLayout)
            }

            val dayCell = inflater.inflate(R.layout.calendar_day_mood_cell, currentWeekLayout, false) as LinearLayout
            val moodIcon = dayCell.findViewById<ImageView>(R.id.iv_mood_icon)

            if (i < offset || dayCounter > daysInMonth) {
                moodIcon.visibility = View.INVISIBLE
                dayCell.isClickable = false
                dayCell.isFocusable = false
            } else {
                val dayOfMonth = dayCounter
                val moodType = moodsMap?.get(dayOfMonth)
                Log.d(TAG, "Day $dayOfMonth: Mood = $moodType")

                moodIcon.setImageResource(getMoodIconRes(moodType))
                moodIcon.visibility = View.VISIBLE

                dayCell.setOnClickListener {
                    Log.d(TAG, "Clicked on day: $dayOfMonth")
                    val intent = Intent(this, NewJournalActivity::class.java).apply {
                        val selectedDate = LocalDate.of(yearMonth.year, yearMonth.month, dayOfMonth)
                        putExtra("SELECTED_DATE", selectedDate.toString())
                    }
                    startActivity(intent)
                }
                dayCounter++
            }
            currentWeekLayout?.addView(dayCell)
        }
    }

    private fun getMoodIconRes(moodType: MoodType?): Int {
        return when (moodType) {
            MoodType.HAPPY -> R.drawable.happyface_ic
            MoodType.NEUTRAL -> R.drawable.neutralface_ic
            MoodType.SAD -> R.drawable.sadface_ic
            MoodType.ANGRY -> R.drawable.angryface_ic
            else -> R.drawable.dottedface
        }
    }

    override fun onBackPressed() {
        super.onBackPressed()
        startActivity(Intent(this, HomeContainerActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        })
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right)
        finish()
    }
}