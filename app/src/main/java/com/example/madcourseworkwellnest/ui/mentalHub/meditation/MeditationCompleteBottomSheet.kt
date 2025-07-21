package com.example.madcourseworkwellnest.meditation

import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import com.example.madcourseworkwellnest.HomeContainerActivity
import com.example.madcourseworkwellnest.R
import com.example.madcourseworkwellnest.data.models.MeditationSession
import com.example.madcourseworkwellnest.data.models.Goal // Import your Goal data model
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MeditationCompleteBottomSheet : BottomSheetDialogFragment() {

    private lateinit var backButton: ImageView
    private lateinit var greatJobTextView: TextView
    private lateinit var newBeginningTextView: TextView
    private lateinit var startAgainButton: Button

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private var currentUserId: String? = null

    private var meditationDurationMinutes: Int = 0
    private var isCompletedNaturally: Boolean = false
    private var nextMeditationDayCount: Int = 1 // This will be the day count for the *next* session

    private val TAG = "MeditationCompleteBS"

    companion object {
        const val ARG_DURATION_MINUTES = "MEDITATION_DURATION_MINUTES"
        const val ARG_IS_COMPLETED_NATURALLY = "IS_COMPLETED_NATURALLY"
        // No longer passing meditationDayCount directly to the bottom sheet for saving
        // as it's calculated here for the session, and goal progress is based on daily session count
        // but keeping it if MeditatingActivity needs to pass it for its UI display.

        fun newInstance(durationMinutes: Int, isCompletedNaturally: Boolean, meditationDayCount: Int): MeditationCompleteBottomSheet {
            val fragment = MeditationCompleteBottomSheet()
            val args = Bundle().apply {
                putInt(ARG_DURATION_MINUTES, durationMinutes)
                putBoolean(ARG_IS_COMPLETED_NATURALLY, isCompletedNaturally)
                putInt("MEDITATION_DAY_COUNT", meditationDayCount) // Pass it for MeditatingActivity's 'Start Again'
            }
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setStyle(STYLE_NORMAL, R.style.BottomSheetDialogTheme)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.activity_meditation_completed, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        currentUserId = auth.currentUser?.uid

        arguments?.let {
            meditationDurationMinutes = it.getInt(ARG_DURATION_MINUTES, 0)
            isCompletedNaturally = it.getBoolean(ARG_IS_COMPLETED_NATURALLY, false)
            // Use the passed day count for the *next* session, or get from args if available
            nextMeditationDayCount = it.getInt("MEDITATION_DAY_COUNT", 1)
        }

        backButton = view.findViewById(R.id.back_button_meditation_completed)
        greatJobTextView = view.findViewById(R.id.great_job_text_view)
        newBeginningTextView = view.findViewById(R.id.new_beginning_text_view)
        startAgainButton = view.findViewById(R.id.start_again_button)

        if (isCompletedNaturally) {
            greatJobTextView.text = getString(R.string.great_job)
            newBeginningTextView.text = "You meditated for $meditationDurationMinutes minutes!"
        } else {
            greatJobTextView.text = "Session Ended"
            newBeginningTextView.text = "You meditated for $meditationDurationMinutes minutes. Keep going!"
        }

        backButton.setOnClickListener {
            navigateToMeditationArea()
        }

        startAgainButton.setOnClickListener {
            val intent = Intent(requireContext(), MeditatingActivity::class.java)
            // Pass the calculated *next* day count for the new session's display
            intent.putExtra("MEDITATION_DAY_COUNT", nextMeditationDayCount)
            startActivity(intent)
            dismiss()
        }

        if (currentUserId != null && meditationDurationMinutes > 0) {
            saveMeditationSessionAndGoals(currentUserId!!, meditationDurationMinutes)
        } else if (currentUserId == null) {
            Log.e(TAG, "User ID is null. Cannot save meditation session or update goal.")
            Toast.makeText(requireContext(), "Session not saved: user not logged in.", Toast.LENGTH_SHORT).show()
        } else if (meditationDurationMinutes <= 0) {
            Log.w(TAG, "Meditation duration was 0 or less. Session not saved or goal not updated.")
            Toast.makeText(requireContext(), "Session too short to save.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun saveMeditationSessionAndGoals(userId: String, duration: Int) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // --- Part 1: Determine newDayCountForSession (for streak tracking) ---
                val lastSessionSnapshot = db.collection("meditationStats")
                    .whereEqualTo("userId", userId)
                    .orderBy("timestamp", Query.Direction.DESCENDING)
                    .limit(1)
                    .get()
                    .await()

                var newDayCountForSession = 1
                if (!lastSessionSnapshot.isEmpty) {
                    val lastSession = lastSessionSnapshot.documents[0].toObject(MeditationSession::class.java)
                    lastSession?.let {
                        val lastSessionDate = it.timestamp.toDate()
                        val today = Timestamp.now().toDate()

                        val dateFormat = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
                        if (dateFormat.format(lastSessionDate) == dateFormat.format(today)) {
                            newDayCountForSession = it.dayCount
                        } else {
                            newDayCountForSession = it.dayCount + 1
                        }
                    }
                }
                nextMeditationDayCount = newDayCountForSession + 1 // Update for 'Start Again' button


                // --- Part 2: Save the Meditation Session ---
                val session = MeditationSession(
                    userId = userId,
                    durationMinutes = duration,
                    timestamp = Timestamp.now(),
                    dayCount = newDayCountForSession // This is the consecutive day count
                )

                db.collection("meditationStats")
                    .add(session.toMap())
                    .await()
                Log.d(TAG, "Meditation session saved successfully for user $userId. Duration: $duration min, Day (Consecutive): $newDayCountForSession")


                // --- Part 3: Update the Meditation Goal (today's session count) ---
                updateMeditationGoalProgress(userId)

            } catch (e: Exception) {
                Log.e(TAG, "Error saving meditation session or updating goals: ${e.message}", e)
                launch(Dispatchers.Main) {
                    Toast.makeText(requireContext(), "Failed to save session/update goals: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // NEW FUNCTION to update the meditation goal progress based on TODAY'S SESSION COUNT
    private fun updateMeditationGoalProgress(userId: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val meditationGoalRef = db.collection("users").document(userId)
                    .collection("goals").document("meditation")

                // Calculate today's start and end timestamps
                val calendar = Calendar.getInstance()
                calendar.time = Date()
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                val startOfToday = Timestamp(calendar.time)

                calendar.add(Calendar.DAY_OF_YEAR, 1)
                val endOfToday = Timestamp(calendar.time)

                // Query for sessions completed today
                val todaySessionsSnapshot = db.collection("meditationStats")
                    .whereEqualTo("userId", userId)
                    .whereGreaterThanOrEqualTo("timestamp", startOfToday)
                    .whereLessThan("timestamp", endOfToday)
                    .get()
                    .await()

                val sessionsTodayCount = todaySessionsSnapshot.size() // Get the count of sessions for today

                // Now, update the goal with this count
                val goalSnapshot = meditationGoalRef.get().await()

                if (goalSnapshot.exists()) {
                    // Update existing goal with today's session count
                    meditationGoalRef.update("currentProgress", sessionsTodayCount).await()
                    Log.d(TAG, "Meditation goal progress updated to today's session count: $sessionsTodayCount for user $userId")
                } else {
                    // If the "meditation" goal doesn't exist, create it with today's session count
                    val initialGoal = Goal(
                        id = "meditation",
                        title = "Meditate Today", // Changed title to reflect daily focus
                        iconResId = R.drawable.meditation_ic, // Replace with your actual icon
                        iconTintResId = R.color.primary_green, // Replace with your actual tint color
                        currentProgress = sessionsTodayCount, // Set initial progress to 1 for the first session today
                        totalTarget = 1, // Example: Target 1 session per day
                        unit = "sessions", // Unit changed to 'sessions'
                        isEnabled = true
                    )
                    meditationGoalRef.set(initialGoal.toMap(), SetOptions.merge()).await()
                    Log.d(TAG, "Meditation goal created for user $userId with initial today's session count: $sessionsTodayCount")
                }

            } catch (e: Exception) {
                Log.e(TAG, "Error updating meditation goal progress for today's sessions: ${e.message}", e)
                launch(Dispatchers.Main) {
                    Toast.makeText(requireContext(), "Failed to update meditation goal: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun navigateToMeditationArea() {
        dismiss()
        val intent = Intent(activity, MeditationAreaActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        startActivity(intent)
    }

    override fun onCancel(dialog: DialogInterface) {
        super.onCancel(dialog)
        navigateToMeditationArea()
    }
}