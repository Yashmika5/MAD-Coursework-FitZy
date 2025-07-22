package com.example.madcourseworkwellnest.meditation

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.airbnb.lottie.LottieAnimationView
import com.example.madcourseworkwellnest.R
import com.example.madcourseworkwellnest.data.models.MeditationSession
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MeditationAreaActivity : AppCompatActivity() {

    private lateinit var backButton: ImageView
    private lateinit var sessionsCount: TextView
    private lateinit var streaksCount: TextView
    private lateinit var progressMessage: TextView
    private lateinit var todayText: TextView
    private lateinit var dayText: TextView
    private lateinit var newBeginningText: TextView
    private lateinit var startSessionButton: Button
    private lateinit var meditationAnimation: LottieAnimationView

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private var currentUserId: String? = null

    // Property to store the calculated day count, to be passed to MeditatingActivity
    private var calculatedDayCount: Int = 1 // Default to 1

    private val TAG = "MeditationAreaActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.meditation_area) // Make sure this matches your XML file name

        // Initialize Firebase
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        currentUserId = auth.currentUser?.uid

        // Initialize UI elements
        backButton = findViewById(R.id.backButton)
        sessionsCount = findViewById(R.id.sessionsCount)
        streaksCount = findViewById(R.id.streaksCount)
        progressMessage = findViewById(R.id.progressMessage)
        todayText = findViewById(R.id.todayText)
        dayText = findViewById(R.id.dayText)
        newBeginningText = findViewById(R.id.newBeginningText)
        startSessionButton = findViewById(R.id.startSessionButton)
        meditationAnimation = findViewById(R.id.meditationAnimation) // Lottie animation view

        // Set listeners
        backButton.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        startSessionButton.setOnClickListener {
            startMeditationSession()
        }

        // Set "Today" date
        val dateFormat = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault())
        todayText.text = dateFormat.format(Date())
    }

    override fun onResume() {
        super.onResume()
        // Load user stats whenever the activity becomes visible again
        // This is important when returning from MeditatingActivity or MeditatingCompleteActivity
        if (currentUserId != null) {
            loadUserMeditationStats(currentUserId!!)
        } else {
            Toast.makeText(this, "User not logged in. Please log in to see your stats.", Toast.LENGTH_LONG).show()
            Log.e(TAG, "User ID is null. Cannot load meditation stats.")
            // Optionally, redirect to login screen or show appropriate UI
            sessionsCount.text = "0"
            streaksCount.text = "0"
            progressMessage.text = "Please log in to track your progress."
            dayText.text = "Day 1"
            newBeginningText.text = "Login to begin!"
        }
    }

    private fun loadUserMeditationStats(userId: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Fetch total sessions
                val sessionsSnapshot = db.collection("meditationStats")
                    .whereEqualTo("userId", userId)
                    .get()
                    .await()

                val totalSessions = sessionsSnapshot.size()
                val meditationSessions = sessionsSnapshot.toObjects(MeditationSession::class.java)

                // Calculate streaks (simplified for this example: consecutive days with a session)
                val sortedSessions = meditationSessions.sortedByDescending { it.timestamp.toDate() }
                var currentStreak = 0
                if (sortedSessions.isNotEmpty()) {
                    var lastSessionDate: Date? = null
                    for (session in sortedSessions) {
                        // Format to YYYYMMDD to ignore time
                        val sessionDateFormatted = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(session.timestamp.toDate())

                        if (lastSessionDate == null) {
                            currentStreak = 1
                        } else {
                            val lastSessionDateFormatted = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(lastSessionDate)
                            if (sessionDateFormatted < lastSessionDateFormatted) { // Only consider older dates
                                val diff = (lastSessionDate.time - session.timestamp.toDate().time) / (1000 * 60 * 60 * 24)
                                if (diff.toInt() == 1) { // If it's the very next day
                                    currentStreak++
                                } else if (diff.toInt() > 1) { // Break in streak
                                    break // Streak broken, stop here
                                }
                            } else if (sessionDateFormatted == lastSessionDateFormatted) {
                                // Same day, do nothing for streak calculation
                            }
                        }
                        lastSessionDate = session.timestamp.toDate()
                    }
                }

                // Determine current day count (total unique days with sessions)
                val uniqueDays = meditationSessions.map {
                    SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(it.timestamp.toDate())
                }.distinct().size
                val currentDayCountCalculated = uniqueDays

                // Update UI on main thread
                launch(Dispatchers.Main) {
                    sessionsCount.text = totalSessions.toString()
                    streaksCount.text = currentStreak.toString()

                    if (totalSessions > 0) {
                        progressMessage.text = "Keep up the great work! You've meditated $totalSessions times."
                        dayText.text = "Day $currentDayCountCalculated"
                        newBeginningText.text = "You're doing great!"
                        calculatedDayCount = currentDayCountCalculated // Store for passing
                    } else {
                        progressMessage.text = "Once you start meditating, we will track your progress here."
                        dayText.text = "Day 1" // Reset to Day 1 for new users
                        newBeginningText.text = "New beginning!"
                        calculatedDayCount = 1 // Store for passing
                    }

                    // Optional: Adjust Lottie animation based on progress
                    // if (totalSessions > 0) {
                    //    meditationAnimation.setAnimation("some_other_animation.json")
                    //    meditationAnimation.playAnimation()
                    // }
                }

            } catch (e: Exception) {
                Log.e(TAG, "Error loading meditation stats: ${e.message}", e)
                launch(Dispatchers.Main) {
                    Toast.makeText(this@MeditationAreaActivity, "Failed to load stats: ${e.message}", Toast.LENGTH_LONG).show()
                    // Set default UI values on error
                    sessionsCount.text = "0"
                    streaksCount.text = "0"
                    progressMessage.text = "Could not load stats. Please try again."
                    dayText.text = "Day -"
                    newBeginningText.text = "Error!"
                    calculatedDayCount = 1 // Still default to 1 for starting new session
                }
            }
        }
    }

    private fun startMeditationSession() {
        // Navigate to the MeditatingActivity to begin a session
        val intent = Intent(this, MeditatingActivity::class.java)
        // Pass the calculated day count to MeditatingActivity
        intent.putExtra("MEDITATION_DAY_COUNT", calculatedDayCount)
        startActivity(intent)
    }
}