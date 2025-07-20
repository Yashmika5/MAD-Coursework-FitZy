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
import java.text.DecimalFormat // Import for formatting distance

class StepTrackerViewModel(application: Application) : AndroidViewModel(application), SensorEventListener {

    private val TAG = "StepTrackerViewModel"

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val _currentSteps = MutableLiveData(0)
    val currentSteps: LiveData<Int> = _currentSteps

    private val _stepsGoal = MutableLiveData(10000)
    val stepsGoal: LiveData<Int> = _stepsGoal

    private val _isTracking = MutableLiveData(false)
    val isTracking: LiveData<Boolean> = _isTracking

    // NEW: LiveData for additional metrics
    private val _burnedCalories = MutableLiveData(0)
    val burnedCalories: LiveData<Int> = _burnedCalories

    private val _distanceKm = MutableLiveData(0.0)
    val distanceKm: LiveData<Double> = _distanceKm

    private val _activeMinutes = MutableLiveData(0)
    val activeMinutes: LiveData<Int> = _activeMinutes

    private var sensorManager: SensorManager? = null
    private var stepSensor: Sensor? = null

    private var sensorOffsetAtLastDisplayedReset: Int = 0
    private var lastRawSensorValue: Int = 0
    private var initialOffsetSyncPending: Boolean = false

    private val PREFS_NAME = "StepTrackerPrefs"
    private val KEY_SENSOR_OFFSET = "sensor_offset_at_last_displayed_reset"

    // To estimate distance and calories:
    // These are average values. For more accuracy, you'd need user's weight, height, and gender.
    // Average stride length (meters per step): For an adult, roughly 0.76 meters (2.5 feet)
    private val AVERAGE_STRIDE_LENGTH_METERS = 0.76 // meters per step

    // Calories per step: Highly variable. Roughly 0.04 - 0.05 kcal per step is often cited for average pace.
    // This is a very rough estimate. More precise would use METs and user weight.
    private val KCAL_PER_STEP = 0.04 // kcal per step

    // Active minutes calculation:
    // This is an arbitrary assumption, adjust as needed.
    // Example: Every 100 steps equals roughly 1 active minute.
    // Or, you could tie it to sensor updates over time.
    private val STEPS_PER_ACTIVE_MINUTE = 100


    init {
        Log.d(TAG, "ViewModel initialized.")
        sensorManager = application.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        stepSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

        loadSensorOffsetFromPrefs()
        loadUserData()

        if (stepSensor == null) {
            Log.e(TAG, "Step counter sensor not available on this device.")
            _isTracking.value = false
            Toast.makeText(getApplication(), "Step counter sensor not available", Toast.LENGTH_LONG).show()
        }
    }

    private fun loadSensorOffsetFromPrefs() {
        val prefs = getApplication<Application>().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sensorOffsetAtLastDisplayedReset = prefs.getInt(KEY_SENSOR_OFFSET, 0)
        Log.d(TAG, "loadSensorOffsetFromPrefs: Loaded sensorOffsetAtLastDisplayedReset = $sensorOffsetAtLastDisplayedReset")
        initialOffsetSyncPending = true
    }

    private fun saveSensorOffsetToPrefs(offset: Int) {
        val prefs = getApplication<Application>().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_SENSOR_OFFSET, offset).apply()
        Log.d(TAG, "saveSensorOffsetToPrefs: Saved sensorOffsetAtLastDisplayedReset = $offset")
    }

    private fun loadUserData() {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            Log.e(TAG, "loadUserData: User not authenticated. Cannot load data.")
            _currentSteps.value = 0
            _stepsGoal.value = 10000
            _burnedCalories.value = 0
            _distanceKm.value = 0.0
            _activeMinutes.value = 0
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

                    if (lastResetDate == null ||
                        currentCal.get(Calendar.DAY_OF_YEAR) != lastResetCal.get(Calendar.DAY_OF_YEAR) ||
                        currentCal.get(Calendar.YEAR) != lastResetCal.get(Calendar.YEAR)) {
                        Log.d(TAG, "New day or first user load detected. Triggering daily reset.")
                        resetStepsAndFirestore(0, Timestamp.now()) // Will also reset other metrics
                    } else {
                        _currentSteps.value = user.currentSteps
                        // NEW: Load other metrics from User model (assuming User model has these fields)
                        _burnedCalories.value = user.burnedCalories ?: 0
                        _distanceKm.value = user.distanceKm ?: 0.0
                        _activeMinutes.value = user.activeMinutes ?: 0

                        Log.d(TAG, "User data loaded: currentSteps=${user.currentSteps}, stepsGoal=${user.stepsGoal}, burnedCalories=${user.burnedCalories}, distanceKm=${user.distanceKm}, activeMinutes=${user.activeMinutes}, lastReset=${lastResetDate}")
                        initialOffsetSyncPending = true
                    }
                } else {
                    Log.w(TAG, "User document not found for ID: $userId. Using default values.")
                    Toast.makeText(getApplication(), "User profile not found. Using default goals.", Toast.LENGTH_SHORT).show()
                    _currentSteps.value = 0
                    _stepsGoal.value = 10000
                    _burnedCalories.value = 0
                    _distanceKm.value = 0.0
                    _activeMinutes.value = 0
                    initialOffsetSyncPending = true
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error loading user data for ID $userId: ${e.message}", e)
                Toast.makeText(getApplication(), "Failed to load user data: ${e.message}", Toast.LENGTH_LONG).show()
                _currentSteps.value = 0
                _stepsGoal.value = 10000
                _burnedCalories.value = 0
                _distanceKm.value = 0.0
                _activeMinutes.value = 0
                initialOffsetSyncPending = true
            }
    }

    private fun saveMetricsToFirestore(
        steps: Int,
        calories: Int,
        distance: Double,
        activeMin: Int,
        lastResetDate: Timestamp? = null // Optional for general updates, required for resets
    ) {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            Log.e(TAG, "saveMetricsToFirestore: User not authenticated, cannot save metrics.")
            return
        }

        val updates = mutableMapOf<String, Any>(
            "currentSteps" to steps,
            "burnedCalories" to calories,
            "distanceKm" to distance,
            "activeMinutes" to activeMin
        )
        if (lastResetDate != null) {
            updates["lastStepsResetDate"] = lastResetDate
        }

        viewModelScope.launch {
            db.collection("users").document(userId)
                .update(updates)
                .addOnSuccessListener {
                    Log.v(TAG, "Metrics updated in Firestore: Steps=$steps, Calories=$calories, Distance=$distance, ActiveMin=$activeMin")
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Error updating metrics in Firestore for user $userId: ${e.message}", e)
                }
        }
    }

    private fun resetStepsAndFirestore(newSteps: Int, newResetDate: Timestamp) {
        Log.d(TAG, "resetStepsAndFirestore: Resetting all metrics to 0 for a new day/manual reset.")
        _currentSteps.value = newSteps
        _burnedCalories.value = 0
        _distanceKm.value = 0.0
        _activeMinutes.value = 0

        val userId = auth.currentUser?.uid
        if (userId == null) {
            Log.e(TAG, "resetStepsAndFirestore: User not authenticated, cannot reset steps in Firestore.")
            return
        }

        viewModelScope.launch {
            // Update Firestore with all reset values
            val updates = mapOf(
                "currentSteps" to newSteps,
                "burnedCalories" to 0,
                "distanceKm" to 0.0,
                "activeMinutes" to 0,
                "lastStepsResetDate" to newResetDate
            )
            db.collection("users").document(userId)
                .update(updates)
                .addOnSuccessListener {
                    Log.d(TAG, "resetStepsAndFirestore: Firestore updated (steps=$newSteps, date=$newResetDate, other metrics reset).")

                    // When steps are reset, the current raw sensor value becomes our new offset.
                    // This tells the app to start counting from this point for the new daily count.
                    sensorOffsetAtLastDisplayedReset = lastRawSensorValue
                    saveSensorOffsetToPrefs(sensorOffsetAtLastDisplayedReset)
                    Log.d(TAG, "resetStepsAndFirestore: New sensorOffsetAtLastDisplayedReset (set by reset): $sensorOffsetAtLastDisplayedReset")
                    initialOffsetSyncPending = false // Offset is explicitly set by a reset, no further sync needed immediately.

                    Toast.makeText(getApplication(), "Steps and metrics reset to 0.", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "resetStepsAndFirestore: Error updating steps in Firestore: ${e.message}", e)
                    Toast.makeText(getApplication(), "Failed to reset steps: ${e.message}", Toast.LENGTH_LONG).show()
                }
        }
    }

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

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            if (it.sensor.type == Sensor.TYPE_STEP_COUNTER) {
                val totalStepsFromSensor = it.values[0].toInt()
                lastRawSensorValue = totalStepsFromSensor
                Log.d(TAG, "onSensorChanged: Raw sensor value = $totalStepsFromSensor")

                if (initialOffsetSyncPending) {
                    if (totalStepsFromSensor > 0) {
                        val loadedSteps = _currentSteps.value ?: 0
                        val newCalculatedOffset = totalStepsFromSensor - loadedSteps

                        if (newCalculatedOffset != sensorOffsetAtLastDisplayedReset || (sensorOffsetAtLastDisplayedReset == 0 && loadedSteps == 0)) {
                            sensorOffsetAtLastDisplayedReset = newCalculatedOffset
                            saveSensorOffsetToPrefs(sensorOffsetAtLastDisplayedReset)
                            Log.d(TAG, "onSensorChanged: Initial sensor offset synced/re-calibrated! Offset: $sensorOffsetAtLastDisplayedReset (Sensor: $totalStepsFromSensor, Loaded Steps: $loadedSteps).")
                        } else {
                            Log.d(TAG, "onSensorChanged: sensorOffsetAtLastDisplayedReset ($sensorOffsetAtLastDisplayedReset) already aligned. No change needed.")
                        }
                        initialOffsetSyncPending = false
                    } else {
                        Log.d(TAG, "onSensorChanged: Waiting for positive sensor value to sync offset.")
                    }
                }

                val stepsSinceLastDisplayedReset = totalStepsFromSensor - sensorOffsetAtLastDisplayedReset
                val newCurrentSteps = stepsSinceLastDisplayedReset.coerceAtLeast(0)

                if (_currentSteps.value != newCurrentSteps) {
                    _currentSteps.value = newCurrentSteps
                    Log.d(TAG, "onSensorChanged: Calculated _currentSteps.value = $newCurrentSteps")
                    calculateAndSetAdditionalMetrics(newCurrentSteps) // NEW: Calculate other metrics
                    saveMetricsToFirestore(
                        newCurrentSteps,
                        _burnedCalories.value ?: 0,
                        _distanceKm.value ?: 0.0,
                        _activeMinutes.value ?: 0
                    )
                } else {
                    Log.d(TAG, "onSensorChanged: _currentSteps.value unchanged ($newCurrentSteps). Not updating Firestore.")
                }
                Log.d(TAG, "onSensorChanged: Final State -> totalStepsFromSensor=$totalStepsFromSensor, sensorOffsetAtLastDisplayedReset=$sensorOffsetAtLastDisplayedReset, _currentSteps.value=${_currentSteps.value}")
            }
        }
    }

    // NEW: Function to calculate additional metrics
    private fun calculateAndSetAdditionalMetrics(steps: Int) {
        // Calculate Burned Calories
        val calories = (steps * KCAL_PER_STEP).toInt()
        if (_burnedCalories.value != calories) {
            _burnedCalories.value = calories
            Log.d(TAG, "Calculated Calories: $calories")
        }

        // Calculate Distance (in Kilometers)
        val distanceMeters = steps * AVERAGE_STRIDE_LENGTH_METERS
        val distanceKilometers = distanceMeters / 1000.0
        val df = DecimalFormat("#.#") // Format to one decimal place
        val formattedDistance = df.format(distanceKilometers).toDoubleOrNull() ?: 0.0 // Convert back to Double
        if (_distanceKm.value != formattedDistance) {
            _distanceKm.value = formattedDistance
            Log.d(TAG, "Calculated Distance: $formattedDistance KM")
        }


        // Calculate Active Minutes
        val activeMin = (steps / STEPS_PER_ACTIVE_MINUTE)
        if (_activeMinutes.value != activeMin) {
            _activeMinutes.value = activeMin
            Log.d(TAG, "Calculated Active Minutes: $activeMin")
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        Log.d(TAG, "onAccuracyChanged: Sensor=${sensor?.name}, Accuracy=$accuracy")
    }

    override fun onCleared() {
        super.onCleared()
        sensorManager?.unregisterListener(this)
        Log.d(TAG, "ViewModel onCleared: Listener unregistered.")
    }
}