package com.example.madcourseworkwellnest.ui.trackers.stepTracker

import android.app.Application
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.madcourseworkwellnest.data.models.User // Make sure this import is correct and User has currentSteps: Int and lastStepsResetDate: Timestamp?
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date

class StepTrackerViewModel(application: Application) : AndroidViewModel(application), SensorEventListener {

    private val TAG = "StepTrackerViewModel"

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val _currentSteps = MutableLiveData(0)
    val currentSteps: LiveData<Int> = _currentSteps

    private val _stepsGoal = MutableLiveData(10000)
    val stepsGoal: LiveData<Int> = _stepsGoal

    // Tracking state should default to false initially
    private val _isTracking = MutableLiveData(false)
    val isTracking: LiveData<Boolean> = _isTracking

    private var sensorManager: SensorManager? = null
    private var stepSensor: Sensor? = null

    // This is the CRITICAL offset for `TYPE_STEP_COUNTER`.
    // It represents the raw sensor value that corresponds to '0' on our displayed step count.
    // It is loaded from SharedPreferences at ViewModel init.
    private var sensorOffsetAtLastDisplayedReset: Int = 0

    // To store the latest raw sensor value, used for calculating new offsets on explicit reset.
    private var lastRawSensorValue: Int = 0

    // Flag to ensure the initial sensor offset is correctly synced with Firestore data
    // only once after loading or after a reset.
    private var initialOffsetSyncPending: Boolean = false // Renamed for clarity


    // SharedPreferences keys for the sensor offset
    private val PREFS_NAME = "StepTrackerPrefs"
    private val KEY_SENSOR_OFFSET = "sensor_offset_at_last_displayed_reset"


    init {
        Log.d(TAG, "ViewModel initialized.")
        sensorManager = application.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        stepSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

        // Load the device-specific sensor offset from SharedPreferences first
        loadSensorOffsetFromPrefs()

        // Then load user data (steps, goal, last reset date) from Firestore
        // This will trigger a daily reset check.
        loadUserData()

        if (stepSensor == null) {
            Log.e(TAG, "Step counter sensor not available on this device.")
            _isTracking.value = false // Ensure tracking is off if no sensor
            Toast.makeText(getApplication(), "Step counter sensor not available", Toast.LENGTH_LONG).show()
        }
    }

    // --- SharedPreferences for Sensor Offset ---
    private fun loadSensorOffsetFromPrefs() {
        val prefs = getApplication<Application>().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sensorOffsetAtLastDisplayedReset = prefs.getInt(KEY_SENSOR_OFFSET, 0)
        Log.d(TAG, "loadSensorOffsetFromPrefs: Loaded sensorOffsetAtLastDisplayedReset = $sensorOffsetAtLastDisplayedReset")
        // Always mark sync as pending when ViewModel starts, until onSensorChanged confirms it.
        initialOffsetSyncPending = true
    }

    private fun saveSensorOffsetToPrefs(offset: Int) {
        val prefs = getApplication<Application>().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_SENSOR_OFFSET, offset).apply()
        Log.d(TAG, "saveSensorOffsetToPrefs: Saved sensorOffsetAtLastDisplayedReset = $offset")
    }

    // --- Firestore Data Loading and Daily Reset ---
    private fun loadUserData() {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            Log.e(TAG, "loadUserData: User not authenticated. Cannot load data.")
            _currentSteps.value = 0
            _stepsGoal.value = 10000
            // _isTracking remains false by default, no auto start
            Toast.makeText(getApplication(), "Please log in to track steps.", Toast.LENGTH_LONG).show()
            return
        }

        Log.d(TAG, "Loading user data for ID: $userId")
        db.collection("users").document(userId).get()
            .addOnSuccessListener { document ->
                val user = document.toObject(User::class.java)
                if (user != null) {
                    _stepsGoal.value = user.stepsGoal

                    val lastResetDate = user.lastStepsResetDate?.toDate()
                    val lastResetCal = Calendar.getInstance().apply { time = lastResetDate ?: Date(0) }
                    val currentCal = Calendar.getInstance()

                    // Check if it's a new day (or if lastResetDate was never set - first time user)
                    if (lastResetDate == null ||
                        currentCal.get(Calendar.DAY_OF_YEAR) != lastResetCal.get(Calendar.DAY_OF_YEAR) ||
                        currentCal.get(Calendar.YEAR) != lastResetCal.get(Calendar.YEAR)) {
                        Log.d(TAG, "New day or first user load detected. Triggering daily reset.")
                        // This will also update sensorOffsetAtLastDisplayedReset
                        resetStepsAndFirestore(0, Timestamp.now())
                    } else {
                        // Not a new day, load steps from Firestore
                        _currentSteps.value = user.currentSteps
                        Log.d(TAG, "User data loaded: currentSteps=${user.currentSteps}, stepsGoal=${user.stepsGoal}, lastReset=${lastResetDate}")
                        // Now that Firestore steps are loaded, a sensor offset sync is required on first sensor event.
                        initialOffsetSyncPending = true
                    }
                } else {
                    Log.w(TAG, "User document not found for ID: $userId. Using default values.")
                    Toast.makeText(getApplication(), "User profile not found. Using default goals.", Toast.LENGTH_SHORT).show()
                    _currentSteps.value = 0
                    _stepsGoal.value = 10000
                    initialOffsetSyncPending = true // Also set for default steps
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error loading user data for ID $userId: ${e.message}", e)
                Toast.makeText(getApplication(), "Failed to load user data: ${e.message}", Toast.LENGTH_LONG).show()
                _currentSteps.value = 0
                _stepsGoal.value = 10000
                initialOffsetSyncPending = true // Also set for default steps
            }
    }

    private fun saveCurrentStepsToFirestore(steps: Int) {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            Log.e(TAG, "saveCurrentStepsToFirestore: User not authenticated, cannot save steps.")
            return
        }
        viewModelScope.launch {
            db.collection("users").document(userId)
                .update("currentSteps", steps)
                .addOnSuccessListener {
                    Log.v(TAG, "Steps updated in Firestore: $steps")
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Error updating steps in Firestore for user $userId: ${e.message}", e)
                }
        }
    }

    // This function handles the actual reset logic for both UI and Firestore
    // It's called for manual resets AND daily auto-resets.
    private fun resetStepsAndFirestore(newSteps: Int, newResetDate: Timestamp) {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            Log.e(TAG, "resetStepsAndFirestore: User not authenticated, cannot reset steps in Firestore.")
            return
        }

        viewModelScope.launch {
            // Update Firestore
            db.collection("users").document(userId)
                .update("currentSteps", newSteps, "lastStepsResetDate", newResetDate)
                .addOnSuccessListener {
                    Log.d(TAG, "resetStepsAndFirestore: Firestore updated (steps=$newSteps, date=$newResetDate).")
                    _currentSteps.value = newSteps // Update LiveData after Firestore success

                    // When steps are reset, the current raw sensor value becomes our new offset.
                    // This tells the app to start counting from this point for the new daily count.
                    sensorOffsetAtLastDisplayedReset = lastRawSensorValue
                    saveSensorOffsetToPrefs(sensorOffsetAtLastDisplayedReset)
                    Log.d(TAG, "resetStepsAndFirestore: New sensorOffsetAtLastDisplayedReset (set by reset): $sensorOffsetAtLastDisplayedReset")
                    initialOffsetSyncPending = false // Offset is explicitly set by a reset, no further sync needed immediately.

                    Toast.makeText(getApplication(), "Steps reset to $newSteps.", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "resetStepsAndFirestore: Error updating steps in Firestore: ${e.message}", e)
                    Toast.makeText(getApplication(), "Failed to reset steps: ${e.message}", Toast.LENGTH_LONG).show()
                }
        }
    }

    // --- Public functions for UI interaction ---
    fun startTracking() {
        Log.d(TAG, "startTracking: Called. Current isTracking = ${_isTracking.value}")
        if (stepSensor != null && _isTracking.value == false) {
            _isTracking.value = true
            sensorManager?.registerListener(this, stepSensor, SensorManager.SENSOR_DELAY_FASTEST)
            Log.d(TAG, "startTracking: Sensor listener registered.")
            Toast.makeText(getApplication(), "Step tracking started", Toast.LENGTH_SHORT).show()
        } else if (stepSensor == null) {
            Log.d(TAG, "startTracking: Step sensor is null.")
            Toast.makeText(getApplication(), "Step counter sensor not available", Toast.LENGTH_LONG).show()
        }
    }

    fun pauseTracking() {
        Log.d(TAG, "pauseTracking: Called. Current isTracking = ${_isTracking.value}")
        if (_isTracking.value == true) {
            _isTracking.value = false
            sensorManager?.unregisterListener(this)
            Log.d(TAG, "pauseTracking: Sensor listener unregistered.")
            // Steps are continuously saved to Firestore, so no special save on pause needed here.
            Toast.makeText(getApplication(), "Step tracking paused", Toast.LENGTH_SHORT).show()
        }
    }

    fun resetSteps() {
        Log.d(TAG, "resetSteps: User initiated reset.")
        // User wants to reset steps to 0, so call the internal reset function
        resetStepsAndFirestore(0, Timestamp.now())
    }

    // --- SensorEventListener methods ---
    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            if (it.sensor.type == Sensor.TYPE_STEP_COUNTER) {
                val totalStepsFromSensor = it.values[0].toInt()
                lastRawSensorValue = totalStepsFromSensor // Store the last raw value
                Log.d(TAG, "onSensorChanged: Raw sensor value = $totalStepsFromSensor")

                // CRITICAL LOGIC: Initialize/Re-calibrate sensorOffsetAtLastDisplayedReset on the first sensor event of a session
                // and when a sync is pending.
                if (initialOffsetSyncPending) {
                    if (totalStepsFromSensor > 0) { // Ensure sensor is giving meaningful data
                        val loadedSteps = _currentSteps.value ?: 0
                        // Calculate the offset so that (totalStepsFromSensor - offset) equals the steps loaded from Firestore.
                        // This aligns the sensor's cumulative count with our application's current step count.
                        val newCalculatedOffset = totalStepsFromSensor - loadedSteps

                        // Only update and save if it's truly different or if it's the very first time (offset was 0 and steps 0)
                        if (newCalculatedOffset != sensorOffsetAtLastDisplayedReset || (sensorOffsetAtLastDisplayedReset == 0 && loadedSteps == 0)) {
                            sensorOffsetAtLastDisplayedReset = newCalculatedOffset
                            saveSensorOffsetToPrefs(sensorOffsetAtLastDisplayedReset)
                            Log.d(TAG, "onSensorChanged: Initial sensor offset synced/re-calibrated! Offset: $sensorOffsetAtLastDisplayedReset (Sensor: $totalStepsFromSensor, Loaded Steps: $loadedSteps).")
                        } else {
                            Log.d(TAG, "onSensorChanged: sensorOffsetAtLastDisplayedReset ($sensorOffsetAtLastDisplayedReset) already aligned. No change needed.")
                        }
                        initialOffsetSyncPending = false // Sync complete for this session
                    } else {
                        Log.d(TAG, "onSensorChanged: Waiting for positive sensor value to sync offset.")
                    }
                }

                // Calculate current steps since the last displayed reset point
                val stepsSinceLastDisplayedReset = totalStepsFromSensor - sensorOffsetAtLastDisplayedReset
                val newCurrentSteps = stepsSinceLastDisplayedReset.coerceAtLeast(0) // Ensure it's not negative

                // Only update LiveData and Firestore if the step count actually changed
                if (_currentSteps.value != newCurrentSteps) {
                    _currentSteps.value = newCurrentSteps
                    Log.d(TAG, "onSensorChanged: Calculated _currentSteps.value = $newCurrentSteps")
                    // Save to Firestore frequently (consider debouncing for less frequent writes if needed)
                    saveCurrentStepsToFirestore(newCurrentSteps)
                } else {
                    Log.d(TAG, "onSensorChanged: _currentSteps.value unchanged ($newCurrentSteps). Not updating Firestore.")
                }
                Log.d(TAG, "onSensorChanged: Final State -> totalStepsFromSensor=$totalStepsFromSensor, sensorOffsetAtLastDisplayedReset=$sensorOffsetAtLastDisplayedReset, _currentSteps.value=${_currentSteps.value}")
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        Log.d(TAG, "onAccuracyChanged: Sensor=${sensor?.name}, Accuracy=$accuracy")
    }

    override fun onCleared() {
        super.onCleared()
        sensorManager?.unregisterListener(this)
        Log.d(TAG, "ViewModel onCleared: Listener unregistered.")
        // The last currentSteps value should already be in Firestore.
        // The sensorOffsetAtLastDisplayedReset is saved when it changes (on sync or reset).
    }
}