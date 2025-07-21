package com.example.madcourseworkwellnest.meditation

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.madcourseworkwellnest.HomeContainerActivity // Assuming this is your main app activity
import com.example.madcourseworkwellnest.R
import com.example.madcourseworkwellnest.data.models.MeditationSession // Your data model
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Locale

class MeditatingCompleteActivity : AppCompatActivity() {

    private lateinit var backButton: ImageView
    private lateinit var greatJobTextView: TextView
    private lateinit var newBeginningTextView: TextView
    private lateinit var startAgainButton: Button

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private var currentUserId: String? = null

    private var meditationDurationMinutes: Int = 0
    private var isCompletedNaturally: Boolean = false

    private val TAG = "MeditatingCompleteActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_meditation_completed)

        // Initialize Firebase
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        currentUserId = auth.currentUser?.uid

        // Retrieve data from intent
        meditationDurationMinutes = intent.getIntExtra("MEDITATION_DURATION_MINUTES", 0)
        isCompletedNaturally = intent.getBooleanExtra("IS_COMPLETED_NATURALLY", false)

        // Initialize UI elements
        backButton = findViewById(R.id.back_button_meditation_completed)
        greatJobTextView = findViewById(R.id.great_job_text_view)
        newBeginningTextView = findViewById(R.id.new_beginning_text_view)
        startAgainButton = findViewById(R.id.start_again_button)

        // Update UI based on completion status and duration
        if (isCompletedNaturally) {
            greatJobTextView.text = getString(R.string.great_job) // "Great Job!"
            newBeginningTextView.text = "You meditated for $meditationDurationMinutes minutes!"
        } else {
            greatJobTextView.text = "Session Ended"
            newBeginningTextView.text = "You meditated for $meditationDurationMinutes minutes. Keep going!"
        }

        // Set listeners
        backButton.setOnClickListener {
            navigateToMeditationArea()
        }

        startAgainButton.setOnClickListener {
            // Start a new meditation session directly
            val intent = Intent(this, MeditatingActivity::class.java)
            startActivity(intent)
            finish() // Finish this activity
        }

        // Save session data to Firestore if user is logged in and session has duration
        if (currentUserId != null && meditationDurationMinutes > 0) {
            saveMeditationSession(currentUserId!!, meditationDurationMinutes)
        } else if (currentUserId == null) {
            Log.e(TAG, "User ID is null. Cannot save meditation session.")
            Toast.makeText(this, "Session not saved: user not logged in.", Toast.LENGTH_SHORT).show()
        } else if (meditationDurationMinutes <= 0) {
            Log.w(TAG, "Meditation duration was 0 or less. Session not saved.")
            Toast.makeText(this, "Session too short to save.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun saveMeditationSession(userId: String, duration: Int) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Determine the next day count for the user
                val lastSessionSnapshot = db.collection("meditationStats")
                    .whereEqualTo("userId", userId)
                    .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                    .limit(1)
                    .get()
                    .await()

                var nextDayCount = 1
                if (!lastSessionSnapshot.isEmpty) {
                    val lastSession = lastSessionSnapshot.documents[0].toObject(MeditationSession::class.java)
                    lastSession?.let {
                        val lastSessionDate = it.timestamp.toDate()
                        val today = Timestamp.now().toDate()

                        // Check if the last session was on the same day (to avoid incrementing day for multiple sessions in one day)
                        val dateFormat = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
                        if (dateFormat.format(lastSessionDate) == dateFormat.format(today)) {
                            nextDayCount = it.dayCount
                        } else {
                            nextDayCount = it.dayCount + 1
                        }
                    }
                }

                val session = MeditationSession(
                    userId = userId,
                    durationMinutes = duration,
                    timestamp = Timestamp.now(),
                    dayCount = nextDayCount
                )

                db.collection("meditationStats")
                    .add(session.toMap())
                    .await()
                Log.d(TAG, "Meditation session saved successfully for user $userId. Duration: $duration min, Day: $nextDayCount")

            } catch (e: Exception) {
                Log.e(TAG, "Error saving meditation session: ${e.message}", e)
                launch(Dispatchers.Main) {
                    Toast.makeText(this@MeditatingCompleteActivity, "Failed to save session: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun navigateToMeditationArea() {
        // Navigate back to the MeditationAreaActivity
        val intent = Intent(this, MeditationAreaActivity::class.java)
        // Clear activity stack to prevent going back to MeditatingActivity
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
        finish()
    }

    override fun onBackPressed() {
        // When back button is pressed, navigate to MeditationArea
        navigateToMeditationArea()
        super.onBackPressed()

    }
}