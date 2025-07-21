package com.example.madcourseworkwellnest.ui.trackers.SleepTracker // Adjust to your package structure

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.example.madcourseworkwellnest.R // Make sure this is correct for your R file
import com.example.madcourseworkwellnest.data.repos.SleepRepository
import com.example.madcourseworkwellnest.ui.trackers.sleeptracker.LogSleepActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Locale

class SleepTrackerActivity : AppCompatActivity() {

    private lateinit var backArrow: ImageView
    private lateinit var sleepTrackerTitle: TextView
    private lateinit var avgSleepHoursTextView: TextView // Matches your XML for Avg. Sleep
    private lateinit var goalHitPercentageTextView: TextView // Matches your XML for Goal Hit
    private lateinit var sleepQualityTextView: TextView // Matches your XML for Sleep Quality
    private lateinit var logSleepButton: Button
    private lateinit var recentSleepTitle: TextView
    private lateinit var recentSleepCard: CardView
    private lateinit var recentSleepDuration: TextView
    private lateinit var recentSleepBedTime: TextView

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var sleepRepository: SleepRepository

    private val TAG = "SleepTrackerActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sleeptracker)

        // Initialize Firebase
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        sleepRepository = SleepRepository(auth, db)

        // Initialize UI elements
        backArrow = findViewById(R.id.backArrow)
        sleepTrackerTitle = findViewById(R.id.sleepTrackerTitle)
        avgSleepHoursTextView = findViewById(R.id.avgSleepHours) // Make sure IDs match if different in your XML
        goalHitPercentageTextView = findViewById(R.id.goalHitPercentage) // Make sure IDs match
        sleepQualityTextView = findViewById(R.id.sleepQualityValue) // Make sure IDs match
        logSleepButton = findViewById(R.id.logSleepButton)
        recentSleepTitle = findViewById(R.id.recentSleepTitle)
        recentSleepCard = findViewById(R.id.recentSleepCard)
        recentSleepDuration = findViewById(R.id.recentSleepDuration) // Make sure IDs match
        recentSleepBedTime = findViewById(R.id.recentSleepBedTime) // Make sure IDs match

        // Set listeners
        backArrow.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        logSleepButton.setOnClickListener {
            val intent = Intent(this, LogSleepActivity::class.java) // Start LogSleepActivity
            startActivity(intent)
        }

        // Load data when activity starts
        fetchSleepMetrics()
        fetchLastNightSleep()
    }

    override fun onResume() {
        super.onResume()
        // Refresh data when returning to this activity (e.g., after logging sleep)
        fetchSleepMetrics()
        fetchLastNightSleep()
    }

    private fun fetchSleepMetrics() {
        // You might fetch the user's personal sleep goal here from your User model
        val defaultSleepGoalHours = 7.0 // Example: default to 7 hours
        sleepRepository.getSleepMetrics(
            sleepGoalHours = defaultSleepGoalHours,
            onSuccess = { metrics ->
                avgSleepHoursTextView.text = String.format("%.1fh", metrics.avgSleepHours)
                goalHitPercentageTextView.text = "${metrics.goalHitPercentage}%"
                sleepQualityTextView.text = String.format("%.1f\u2605", metrics.avgSleepQuality)
            },
            onFailure = { e ->
                Log.e(TAG, "Error fetching sleep metrics: ${e.message}", e)
                Toast.makeText(this, "Error loading sleep metrics.", Toast.LENGTH_SHORT).show()
                // Optionally, set default/empty values in UI on failure
                avgSleepHoursTextView.text = "0.0h"
                goalHitPercentageTextView.text = "0%"
                sleepQualityTextView.text = "0.0\u2605"
            }
        )
    }

    private fun fetchLastNightSleep() {
        sleepRepository.getLastNightSleep(
            onSuccess = { sleepRecord ->
                if (sleepRecord != null) {
                    recentSleepTitle.text = "Recent Sleep" // Change title if data exists
                    recentSleepCard.visibility = android.view.View.VISIBLE // Show card
                    recentSleepDuration.text = String.format("%.1fh", sleepRecord.durationHours)

                    // Format bed time
                    val bedTime = sleepRecord.bedTime?.toDate()
                    if (bedTime != null) {
                        val bedTimeFormatter = SimpleDateFormat("hh:mm a", Locale.getDefault())
                        recentSleepBedTime.text = bedTimeFormatter.format(bedTime)
                    } else {
                        recentSleepBedTime.text = "N/A"
                    }
                } else {
                    recentSleepTitle.text = "No Recent Sleep Data"
                    recentSleepCard.visibility = android.view.View.GONE // Hide card if no data
                }
            },
            onFailure = { e ->
                Log.e(TAG, "Error fetching last night sleep: ${e.message}", e)
                Toast.makeText(this, "Error loading recent sleep data.", Toast.LENGTH_SHORT).show()
                recentSleepTitle.text = "Error Loading Data"
                recentSleepCard.visibility = android.view.View.GONE
            }
        )
    }
}