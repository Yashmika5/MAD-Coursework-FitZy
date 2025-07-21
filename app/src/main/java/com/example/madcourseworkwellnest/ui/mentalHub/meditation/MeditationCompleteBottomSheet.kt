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
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Locale

class MeditationCompleteBottomSheet : BottomSheetDialogFragment() { // Changed base class

    private lateinit var backButton: ImageView
    private lateinit var greatJobTextView: TextView
    private lateinit var newBeginningTextView: TextView
    private lateinit var startAgainButton: Button

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private var currentUserId: String? = null

    private var meditationDurationMinutes: Int = 0
    private var isCompletedNaturally: Boolean = false
    private var passedMeditationDayCount: Int = 1 // To potentially pass back or use here

    private val TAG = "MeditationCompleteBS" // Changed TAG

    // Companion object for creating instances with arguments
    companion object {
        const val ARG_DURATION_MINUTES = "MEDITATION_DURATION_MINUTES"
        const val ARG_IS_COMPLETED_NATURALLY = "IS_COMPLETED_NATURALLY"
        const val ARG_MEDITATION_DAY_COUNT = "MEDITATION_DAY_COUNT" // To pass if needed

        fun newInstance(durationMinutes: Int, isCompletedNaturally: Boolean, meditationDayCount: Int): MeditationCompleteBottomSheet {
            val fragment = MeditationCompleteBottomSheet()
            val args = Bundle().apply {
                putInt(ARG_DURATION_MINUTES, durationMinutes)
                putBoolean(ARG_IS_COMPLETED_NATURALLY, isCompletedNaturally)
                putInt(ARG_MEDITATION_DAY_COUNT, meditationDayCount)
            }
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Set style for rounded corners (optional, but common for bottom sheets)
        setStyle(STYLE_NORMAL, R.style.BottomSheetDialogTheme) // You might need to define this style
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.activity_meditation_completed, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Initialize Firebase - use requireContext() for context
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        currentUserId = auth.currentUser?.uid

        // Retrieve data from arguments (instead of intent)
        arguments?.let {
            meditationDurationMinutes = it.getInt(ARG_DURATION_MINUTES, 0)
            isCompletedNaturally = it.getBoolean(ARG_IS_COMPLETED_NATURALLY, false)
            passedMeditationDayCount = it.getInt(ARG_MEDITATION_DAY_COUNT, 1)
        }

        // Initialize UI elements using 'view.findViewById'
        backButton = view.findViewById(R.id.back_button_meditation_completed)
        greatJobTextView = view.findViewById(R.id.great_job_text_view)
        newBeginningTextView = view.findViewById(R.id.new_beginning_text_view)
        startAgainButton = view.findViewById(R.id.start_again_button)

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
            // Start a new meditation session directly (from the bottom sheet)
            val intent = Intent(requireContext(), MeditatingActivity::class.java)
            // Pass the day count back to MeditatingActivity so it shows the correct day
            intent.putExtra("MEDITATION_DAY_COUNT", passedMeditationDayCount)
            startActivity(intent)
            dismiss() // Dismiss the bottom sheet
        }

        // Save session data to Firestore if user is logged in and session has duration
        if (currentUserId != null && meditationDurationMinutes > 0) {
            saveMeditationSession(currentUserId!!, meditationDurationMinutes)
        } else if (currentUserId == null) {
            Log.e(TAG, "User ID is null. Cannot save meditation session.")
            Toast.makeText(requireContext(), "Session not saved: user not logged in.", Toast.LENGTH_SHORT).show()
        } else if (meditationDurationMinutes <= 0) {
            Log.w(TAG, "Meditation duration was 0 or less. Session not saved.")
            Toast.makeText(requireContext(), "Session too short to save.", Toast.LENGTH_SHORT).show()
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
                    .add(session.toMap()) // Assuming MeditationSession has a toMap() method
                    .await()
                Log.d(TAG, "Meditation session saved successfully for user $userId. Duration: $duration min, Day: $nextDayCount")

            } catch (e: Exception) {
                Log.e(TAG, "Error saving meditation session: ${e.message}", e)
                launch(Dispatchers.Main) {
                    Toast.makeText(requireContext(), "Failed to save session: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun navigateToMeditationArea() {
        // Dismiss the bottom sheet
        dismiss()
        // Navigate back to the MeditationAreaActivity
        // If MeditationAreaActivity is already in the back stack, use CLEAR_TOP
        val intent = Intent(activity, MeditationAreaActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        startActivity(intent)
        // If you were launching MeditatingCompleteActivity FROM MeditatingActivity,
        // and you want to ensure MeditatingActivity is also finished,
        // you might need to handle this in MeditatingActivity itself or adjust flags.
    }

    // Optional: Override onCancel if you want specific behavior when the bottom sheet is dismissed by dragging down
    override fun onCancel(dialog: DialogInterface) {
        super.onCancel(dialog)
        navigateToMeditationArea() // Same behavior as back button
    }
}