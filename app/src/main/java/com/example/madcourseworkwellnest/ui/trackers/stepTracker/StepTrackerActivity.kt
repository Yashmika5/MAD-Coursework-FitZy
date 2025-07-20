package com.example.madcourseworkwellnest.ui.trackers.stepTracker

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.madcourseworkwellnest.R // Make sure this R import is correct for your project
import com.google.android.material.button.MaterialButton
import java.text.NumberFormat
import java.util.Locale

// Import the CircularProgressBar library class
import com.mikhaellopez.circularprogressbar.CircularProgressBar


class StepTrackerActivity : AppCompatActivity() {

    private val viewModel: StepTrackerViewModel by viewModels()
    private val TAG = "StepTrackerActivity" // Define a TAG for logging

    private lateinit var stepsCountTextView: TextView
    private lateinit var stepsGoalTextView: TextView
    private lateinit var dailyGoalPercentageTextView: TextView
    private lateinit var stepsToGoTextView: TextView
    private lateinit var pauseButton: MaterialButton // This button will act as Start/Pause
    private lateinit var resetButton: MaterialButton
    private lateinit var backArrow: ImageView

    // Declare the CircularProgressBar
    private lateinit var circularProgressBar: CircularProgressBar

    // Permission request launcher
    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean ->
            if (isGranted) {
                Log.d(TAG, "ACTIVITY_RECOGNITION permission granted.")
                Toast.makeText(this, "Permission granted! Tap 'Start' to begin tracking.", Toast.LENGTH_SHORT).show()
                // Do NOT call viewModel.startTracking() here. User must tap the button.
            } else {
                Log.w(TAG, "ACTIVITY_RECOGNITION permission denied.")
                Toast.makeText(this, "Permission denied. Step counter may not work.", Toast.LENGTH_LONG).show()
                // Disable tracking-related UI elements if permission is crucial
                pauseButton.isEnabled = false // Disable the start/pause button
                resetButton.isEnabled = false // Disable the reset button
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(TAG, "onCreate: Activity started.")
        setContentView(R.layout.activity_steptracker) // Ensure this XML layout name is correct

        // Initialize UI elements
        stepsCountTextView = findViewById(R.id.steps_count)
        stepsGoalTextView = findViewById(R.id.steps_goal)
        dailyGoalPercentageTextView = findViewById(R.id.daily_goal_percentage)
        stepsToGoTextView = findViewById(R.id.steps_to_go)
        pauseButton = findViewById(R.id.pause_button) // This will be used for Start/Pause
        resetButton = findViewById(R.id.reset_button)
        backArrow = findViewById(R.id.back_arrow)
        circularProgressBar = findViewById(R.id.circular_progress_bar) // Initialize it here

        // Log successful initialization of UI elements
        Log.d(TAG, "onCreate: UI elements initialized.")

        // Set up click listeners
        backArrow.setOnClickListener {
            Log.d(TAG, "Back arrow clicked.")
            onBackPressedDispatcher.onBackPressed()
        }

        pauseButton.setOnClickListener {
            Log.d(TAG, "Pause/Start button clicked. Current tracking state: ${viewModel.isTracking.value}")
            if (viewModel.isTracking.value == true) {
                viewModel.pauseTracking()
            } else {
                // Before starting, always check/request permission
                if (checkActivityRecognitionPermission()) {
                    // Permission is granted, proceed to start tracking
                    viewModel.startTracking()
                } else {
                    // Permission request has been launched by checkActivityRecognitionPermission()
                    // User will grant permission, then they can tap 'Start' again.
                    Log.d(TAG, "Permission not granted, requesting for start action.")
                    Toast.makeText(this, "Please grant Activity Recognition permission to start.", Toast.LENGTH_SHORT).show()
                }
            }
        }

        resetButton.setOnClickListener {
            Log.d(TAG, "Reset button clicked.")
            viewModel.resetSteps()
        }

        // Observe LiveData from ViewModel
        viewModel.currentSteps.observe(this) { steps ->
            Log.d(TAG, "currentSteps LiveData updated: $steps")
            stepsCountTextView.text = NumberFormat.getNumberInstance(Locale.US).format(steps)
            updateGoalProgress(steps, viewModel.stepsGoal.value ?: 10000)
        }

        viewModel.stepsGoal.observe(this) { goal ->
            Log.d(TAG, "stepsGoal LiveData updated: $goal")
            stepsGoalTextView.text = getString(R.string.steps_goal_text, NumberFormat.getNumberInstance(Locale.US).format(goal))
            updateGoalProgress(viewModel.currentSteps.value ?: 0, goal)
        }

        viewModel.isTracking.observe(this) { isTracking ->
            Log.d(TAG, "isTracking LiveData updated: $isTracking")
            updatePauseButtonUI(isTracking)
        }

        // Initial permission check when activity starts
        // This will request permission if needed, but WON'T AUTO-START tracking.
        Log.d(TAG, "Performing initial permission check on Activity onCreate.")
        checkActivityRecognitionPermission()
    }

    private fun checkActivityRecognitionPermission(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) { // Android 10 (API 29) and above
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACTIVITY_RECOGNITION)
                != PackageManager.PERMISSION_GRANTED
            ) {
                Log.d(TAG, "Requesting ACTIVITY_RECOGNITION permission...")
                requestPermissionLauncher.launch(android.Manifest.permission.ACTIVITY_RECOGNITION)
                return false // Permission not yet granted, request initiated
            }
        }
        // For older Android versions or if permission is already granted
        Log.d(TAG, "ACTIVITY_RECOGNITION permission already granted or not required for this API level.")
        return true // Permission is granted or not needed
    }

    private fun updatePauseButtonUI(isTracking: Boolean) {
        if (isTracking) {
            pauseButton.text = getString(R.string.pause_button_text)
            pauseButton.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.red_button))
            Log.d(TAG, "Pause button UI updated to 'Pause'.")
        } else {
            pauseButton.text = getString(R.string.start_button_text)
            pauseButton.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.primary_green))
            Log.d(TAG, "Pause button UI updated to 'Start'.")
        }
    }

    private fun updateGoalProgress(currentSteps: Int, stepsGoal: Int) {
        val percentage = if (stepsGoal > 0) (currentSteps.toFloat() / stepsGoal) * 100 else 0f
        dailyGoalPercentageTextView.text = getString(R.string.daily_goal_percentage_text, percentage.toInt())

        val stepsToGo = (stepsGoal - currentSteps).coerceAtLeast(0)
        stepsToGoTextView.text = getString(R.string.steps_to_go_text, NumberFormat.getNumberInstance(Locale.US).format(stepsToGo))

        circularProgressBar.setProgressWithAnimation(percentage, 800) // Animate over 800 milliseconds

        Log.d(TAG, "Goal progress updated: Current=$currentSteps, Goal=$stepsGoal, Percentage=${percentage.toInt()}%, ToGo=$stepsToGo")
    }

    // You might need these string resources in your strings.xml
    /*
    <string name="steps_goal_text">Goal: %s</string>
    <string name="daily_goal_percentage_text">%d%% of daily goal</string>
    <string name="steps_to_go_text">%s steps to go</string>
    <string name="pause_button_text">Pause Tracking</string>
    <string name="start_button_text">Start Tracking</string>
    */
}