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
import com.example.madcourseworkwellnest.R
import com.google.android.material.button.MaterialButton
import java.text.NumberFormat
import java.util.Locale

import com.mikhaellopez.circularprogressbar.CircularProgressBar


class StepTrackerActivity : AppCompatActivity() {

    private val viewModel: StepTrackerViewModel by viewModels()
    private val TAG = "StepTrackerActivity"

    private lateinit var stepsCountTextView: TextView
    private lateinit var stepsGoalTextView: TextView
    private lateinit var dailyGoalPercentageTextView: TextView
    private lateinit var stepsToGoTextView: TextView
    private lateinit var pauseButton: MaterialButton
    private lateinit var resetButton: MaterialButton
    private lateinit var backArrow: ImageView

    private lateinit var circularProgressBar: CircularProgressBar

    // NEW: Text views for the metric cards
    private lateinit var caloriesTextView: TextView
    private lateinit var distanceTextView: TextView
    private lateinit var activeMinutesTextView: TextView

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean ->
            if (isGranted) {
                Log.d(TAG, "ACTIVITY_RECOGNITION permission granted.")
                Toast.makeText(this, "Permission granted! Tap 'Start' to begin tracking.", Toast.LENGTH_SHORT).show()
            } else {
                Log.w(TAG, "ACTIVITY_RECOGNITION permission denied.")
                Toast.makeText(this, "Permission denied. Step counter may not work.", Toast.LENGTH_LONG).show()
                pauseButton.isEnabled = false
                resetButton.isEnabled = false
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(TAG, "onCreate: Activity started.")
        setContentView(R.layout.activity_steptracker)

        // Initialize UI elements
        stepsCountTextView = findViewById(R.id.steps_count)
        stepsGoalTextView = findViewById(R.id.steps_goal)
        dailyGoalPercentageTextView = findViewById(R.id.daily_goal_percentage)
        stepsToGoTextView = findViewById(R.id.steps_to_go)
        pauseButton = findViewById(R.id.pause_button)
        resetButton = findViewById(R.id.reset_button)
        backArrow = findViewById(R.id.back_arrow)
        circularProgressBar = findViewById(R.id.circular_progress_bar)

        // NEW: Initialize metric card Text views
        caloriesTextView = findViewById(R.id.calories_value_text_view) // You need to add IDs to these TextViews in XML
        distanceTextView = findViewById(R.id.distance_value_text_view)
        activeMinutesTextView = findViewById(R.id.active_minutes_value_text_view)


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
                if (checkActivityRecognitionPermission()) {
                    viewModel.startTracking()
                } else {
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

        // NEW: Observe LiveData for additional metrics
        viewModel.burnedCalories.observe(this) { calories ->
            Log.d(TAG, "burnedCalories LiveData updated: $calories")
            caloriesTextView.text = calories.toString() // Or use NumberFormat if you expect large numbers
        }

        viewModel.distanceKm.observe(this) { distance ->
            Log.d(TAG, "distanceKm LiveData updated: $distance")
            // Format to one decimal place for display
            distanceTextView.text = String.format(Locale.US, "%.1f", distance)
        }

        viewModel.activeMinutes.observe(this) { minutes ->
            Log.d(TAG, "activeMinutes LiveData updated: $minutes")
            activeMinutesTextView.text = minutes.toString()
        }

        Log.d(TAG, "Performing initial permission check on Activity onCreate.")
        checkActivityRecognitionPermission()
    }

    private fun checkActivityRecognitionPermission(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACTIVITY_RECOGNITION)
                != PackageManager.PERMISSION_GRANTED
            ) {
                Log.d(TAG, "Requesting ACTIVITY_RECOGNITION permission...")
                requestPermissionLauncher.launch(android.Manifest.permission.ACTIVITY_RECOGNITION)
                return false
            }
        }
        Log.d(TAG, "ACTIVITY_RECOGNITION permission already granted or not required for this API level.")
        return true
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

        circularProgressBar.setProgressWithAnimation(percentage, 800)

        Log.d(TAG, "Goal progress updated: Current=$currentSteps, Goal=$stepsGoal, Percentage=${percentage.toInt()}%, ToGo=$stepsToGo")
    }
}