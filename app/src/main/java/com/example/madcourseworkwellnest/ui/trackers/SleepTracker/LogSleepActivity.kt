package com.example.madcourseworkwellnest.ui.trackers.sleeptracker // Adjust to your package structure

import android.app.TimePickerDialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.madcourseworkwellnest.R
import com.example.madcourseworkwellnest.data.models.SleepRecord
import com.example.madcourseworkwellnest.data.repos.SleepRepository
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class LogSleepActivity : AppCompatActivity() {

    private lateinit var backArrow: ImageView
    private lateinit var bedTimeEditText: EditText
    private lateinit var wakeTimeEditText: EditText
    private lateinit var starImageViews: List<ImageView>
    private lateinit var notesEditText: EditText
    private lateinit var charCountTextView: TextView
    private lateinit var logSleepButton: Button

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var sleepRepository: SleepRepository

    private var selectedSleepQuality: Int = 0 // Stores the selected star rating
    private val MAX_NOTES_LENGTH = 500

    // Store selected date and time for bed and wake times
    // The date part will default to the current day unless explicitly set otherwise.
    private var bedCalendar: Calendar = Calendar.getInstance()
    private var wakeCalendar: Calendar = Calendar.getInstance()

    private val TAG = "LogSleepActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_logsleep)

        // Initialize Firebase
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        sleepRepository = SleepRepository(auth, db)

        // Initialize UI elements
        backArrow = findViewById(R.id.backArrow)
        bedTimeEditText = findViewById(R.id.bedTimeEditText)
        wakeTimeEditText = findViewById(R.id.wakeTimeEditText)
        starImageViews = listOf(
            findViewById(R.id.star1),
            findViewById(R.id.star2),
            findViewById(R.id.star3),
            findViewById(R.id.star4),
            findViewById(R.id.star5)
        )
        notesEditText = findViewById(R.id.notesEditText)
        charCountTextView = findViewById(R.id.charCountTextView)
        logSleepButton = findViewById(R.id.logSleepButton)


        // Set listeners for time EditTexts
        // --- MODIFIED HERE ---
        // Directly show TimePickerDialog
        bedTimeEditText.setOnClickListener { showTimePicker(bedTimeEditText, bedCalendar) }
        bedTimeEditText.isFocusable = false
        bedTimeEditText.isLongClickable = false

        wakeTimeEditText.setOnClickListener { showTimePicker(wakeTimeEditText, wakeCalendar) }
        wakeTimeEditText.isFocusable = false
        wakeTimeEditText.isLongClickable = false
        // --- END MODIFIED ---


        setupStarRating()
        setupNotesEditText()

        logSleepButton.setOnClickListener {
            logSleepEntry()
        }

        // --- OPTIONAL: Set initial default times ---
        // This is a common pattern for sleep tracking:
        // Default Bed Time to current time, or yesterday evening
        // Default Wake Time to current time
        val now = Calendar.getInstance()
        wakeCalendar.time = now.time // Wake time defaults to "now"
        updateTimeEditText(wakeTimeEditText, wakeCalendar) // Update UI

        // For Bed Time, it's common to default to, say, 8-10 hours before wake time,
        // or set to previous day's evening. For simplicity, let's just make it current time for now.
        // If you want "yesterday evening," uncomment the line below and adjust logic.
        // bedCalendar.add(Calendar.HOUR_OF_DAY, -8) // Example: 8 hours ago
        bedCalendar.time = now.time // Bed time also defaults to "now" initially
        updateTimeEditText(bedTimeEditText, bedCalendar) // Update UI

        updateStarRatingUI() // Set initial star rating (default to 0)
    }

    // --- MODIFIED / SIMPLIFIED FUNCTION ---
    // This function now only shows the TimePickerDialog
    private fun showTimePicker(editText: EditText, calendar: Calendar) {
        val currentHour = calendar.get(Calendar.HOUR_OF_DAY)
        val currentMinute = calendar.get(Calendar.MINUTE)

        val timePickerDialog = TimePickerDialog(
            this,
            { _, hourOfDay, minute ->
                calendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
                calendar.set(Calendar.MINUTE, minute)
                updateTimeEditText(editText, calendar) // Use new time-only update function
            },
            currentHour, currentMinute, false // false for 12-hour format, true for 24-hour format
        )
        timePickerDialog.show()
    }
    // --- END MODIFIED / SIMPLIFIED FUNCTION ---


    // --- NEW FUNCTION: Update EditText with Time Only ---
    // This now only formats and displays the time, not the date.
    private fun updateTimeEditText(editText: EditText, calendar: Calendar) {
        val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
        editText.setText(timeFormat.format(calendar.time))
    }


    private fun setupStarRating() {
        starImageViews.forEachIndexed { index, imageView ->
            imageView.setOnClickListener {
                selectedSleepQuality = index + 1 // Stars are 1-indexed
                updateStarRatingUI()
            }
        }
    }

    private fun updateStarRatingUI() {
        for (i in starImageViews.indices) {
            if (i < selectedSleepQuality) {
                starImageViews[i].setImageDrawable(ContextCompat.getDrawable(this, R.drawable.ic_star_filled))
                starImageViews[i].setColorFilter(ContextCompat.getColor(this, R.color.star_filled_color))
            } else {
                starImageViews[i].setImageDrawable(ContextCompat.getDrawable(this, R.drawable.ic_star_unfilled))
                starImageViews[i].setColorFilter(ContextCompat.getColor(this, R.color.star_unfilled_color))
            }
        }
    }

    private fun setupNotesEditText() {
        notesEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable?) {
                val currentLength = s?.length ?: 0
                charCountTextView.text = "$currentLength/$MAX_NOTES_LENGTH"
            }
        })
    }

    private fun logSleepEntry() {
        // We still need the full Date object including year/month/day for Timestamp creation
        // The Calendar instances (bedCalendar, wakeCalendar) retain their date,
        // which by default will be the current date if no DatePicker was used.
        val bedTime = bedCalendar.time
        val wakeTime = wakeCalendar.time
        val notes = notesEditText.text.toString().trim()

        if (bedTimeEditText.text.isNullOrBlank() || wakeTimeEditText.text.isNullOrBlank()) {
            Toast.makeText(this, "Please select both Bed Time and Wake Time.", Toast.LENGTH_SHORT).show()
            return
        }

        if (selectedSleepQuality == 0) {
            Toast.makeText(this, "Please select your Sleep Quality.", Toast.LENGTH_SHORT).show()
            return
        }

        // --- IMPORTANT LOGIC FOR CROSSING MIDNIGHT ---
        // If the wake time is earlier than the bed time, it means the sleep crossed midnight.
        // We need to adjust the 'wakeCalendar' date to the *next day* for correct duration calculation.
        // The 'SleepRecord' data class handles this calculation, but for the Calendars here,
        // it's crucial if you pass these exact Calendar.time objects to Firebase.
        if (wakeTime.before(bedTime)) {
            // Wake time is on the next day
            Log.w(TAG, "Wake time is before bed time. Assuming sleep crossed midnight and adjusting wake date.")
            wakeCalendar.add(Calendar.DAY_OF_YEAR, 1) // Add one day to wakeCalendar
            // Note: The UI EditText will not reflect this date change unless you re-call updateTimeEditText,
            // but the underlying 'wakeCalendar' now has the correct date for Firebase Timestamp.
        }

        // Convert java.util.Date to Firebase Timestamp
        val bedTimestamp = Timestamp(bedTime)
        val wakeTimestamp = Timestamp(wakeCalendar.time) // Use potentially adjusted wakeCalendar.time

        sleepRepository.logSleep(
            bedTime = bedTimestamp,
            wakeTime = wakeTimestamp,
            sleepQuality = selectedSleepQuality,
            notes = notes,
            onSuccess = {
                Toast.makeText(this, "Sleep logged successfully!", Toast.LENGTH_SHORT).show()
                finish() // Go back to SleepTrackerActivity
            },
            onFailure = { e ->
                Log.e(TAG, "Failed to log sleep: ${e.message}", e)
                Toast.makeText(this, "Failed to log sleep: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        )
    }
}