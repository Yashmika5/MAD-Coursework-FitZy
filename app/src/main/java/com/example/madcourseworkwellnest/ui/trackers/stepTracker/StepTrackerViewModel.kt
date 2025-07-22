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
import com.example.madcourseworkwellnest.R
import com.example.madcourseworkwellnest.data.models.User
import com.example.madcourseworkwellnest.data.models.Goal
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.DecimalFormat
import java.util.Calendar
import java.util.Date

class StepTrackerViewModel(application: Application) : AndroidViewModel(application), SensorEventListener {

    private val TAG = "StepTrackerViewModel"

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    // --- LiveData for Step Tracker Metrics ---
    private val _currentSteps = MutableLiveData(0)
    val currentSteps: LiveData<Int> = _currentSteps

    private val _stepGoalObject = MutableLiveData<Goal?>() // Correctly nullable
    val stepGoalObject: LiveData<Goal?> = _stepGoalObject

    private val _isTracking = MutableLiveData(false)
    val isTracking: LiveData<Boolean> = _isTracking

    private val _burnedCalories = MutableLiveData(0)
    val burnedCalories: LiveData<Int> = _burnedCalories

    private val _distanceKm = MutableLiveData(0.0)
    val distanceKm: LiveData<Double> = _distanceKm

    private val _activeMinutes = MutableLiveData(0)
    val activeMinutes: LiveData<Int> = _activeMinutes

    // --- Sensor and Offset Management ---
    private var sensorManager: SensorManager? = null
    private var stepSensor: Sensor? = null
    private var sensorOffsetAtLastDisplayedReset: Int = 0
    private var lastRawSensorValue: Int = 0
    private var initialOffsetSyncPending: Boolean = false

    private val PREFS_NAME = "StepTrackerPrefs"
    private val KEY_SENSOR_OFFSET = "sensor_offset_at_last_displayed_reset"

    // --- Constants for Metric Calculations ---
    private val AVERAGE_STRIDE_LENGTH_METERS = 0.76
    private val KCAL_PER_STEP = 0.04
    private val STEPS_PER_ACTIVE_MINUTE = 100

    init {
        Log.d(TAG, "ViewModel initialized.")
        sensorManager = application.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        stepSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

        _stepGoalObject.value = Goal(
            id = "steps",
            title = application.getString(R.string.step_tracker_title),
            iconResId = R.drawable.ic_flame,
            iconTintResId = R.color.primary_blue,
            totalTarget = 10000,
            unit = application.getString(R.string.steps_unit)
        )

        loadSensorOffsetFromPrefs()
        loadUserDataAndGoals()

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

    private fun loadUserDataAndGoals() {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            Log.e(TAG, "loadUserDataAndGoals: User not authenticated. Cannot load data.")
            _currentSteps.value = 0
            _burnedCalories.value = 0
            _distanceKm.value = 0.0
            _activeMinutes.value = 0
            _stepGoalObject.value = _stepGoalObject.value?.copy(currentProgress = 0, totalTarget = 10000)
            Toast.makeText(getApplication(), "Please log in to track steps.", Toast.LENGTH_LONG).show()
            return
        }

        viewModelScope.launch {
            try {
                val userDocument = db.collection("users").document(userId).get().await()
                val user = userDocument.toObject(User::class.java)

                val goalDocument = db.collection("users").document(userId)
                    .collection("goals").document("steps").get().await()
                var loadedGoal = goalDocument.toObject(Goal::class.java)

                if (loadedGoal == null) {
                    Log.d(TAG, "No 'steps' goal found in Firestore. Creating default.")
                    val defaultGoal = _stepGoalObject.value!!.copy( // !! safe as initialized in init
                        id = "steps",
                        currentProgress = 0,
                        totalTarget = user?.stepsGoal ?: 10000,
                        isEnabled = true
                    )
                    db.collection("users").document(userId).collection("goals").document("steps").set(defaultGoal.toMap()).await()
                    loadedGoal = defaultGoal
                    Log.d(TAG, "Default 'steps' goal created and saved to Firestore.")
                } else {
                    loadedGoal = loadedGoal.copy(
                        iconResId = _stepGoalObject.value!!.iconResId,
                        iconTintResId = _stepGoalObject.value!!.iconTintResId,
                        title = _stepGoalObject.value!!.title,
                        unit = _stepGoalObject.value!!.unit
                    )
                    Log.d(TAG, "Loaded 'steps' goal from Firestore: ${loadedGoal.currentProgress}/${loadedGoal.totalTarget}")
                }

                _stepGoalObject.value = loadedGoal

                val lastResetDate = user?.lastStepsResetDate?.toDate()
                val lastResetCal = Calendar.getInstance().apply { time = lastResetDate ?: Date(0) }
                val currentCal = Calendar.getInstance()

                if (lastResetDate == null ||
                    currentCal.get(Calendar.DAY_OF_YEAR) != lastResetCal.get(Calendar.DAY_OF_YEAR) ||
                    currentCal.get(Calendar.YEAR) != lastResetCal.get(Calendar.YEAR)) {
                    Log.d(TAG, "New day or first user load detected. Triggering daily reset.")
                    resetStepsAndFirestore(0, Timestamp.now())
                } else {
                    _currentSteps.value = loadedGoal.currentProgress
                    _burnedCalories.value = user?.burnedCalories ?: 0
                    _distanceKm.value = user?.distanceKm ?: 0.0
                    _activeMinutes.value = user?.activeMinutes ?: 0

                    Log.d(TAG, "User and Goal data loaded: currentSteps=${_currentSteps.value}, goalTarget=${loadedGoal.totalTarget}, burnedCalories=${_burnedCalories.value}, distanceKm=${_distanceKm.value}, activeMinutes=${_activeMinutes.value}, lastReset=${lastResetDate}")
                    initialOffsetSyncPending = true
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading user or goal data for ID $userId: ${e.message}", e)
                Toast.makeText(getApplication(), "Failed to load data: ${e.message}", Toast.LENGTH_LONG).show()
                _currentSteps.value = 0
                _burnedCalories.value = 0
                _distanceKm.value = 0.0
                _activeMinutes.value = 0
                _stepGoalObject.value = _stepGoalObject.value?.copy(currentProgress = 0, totalTarget = 10000)
                initialOffsetSyncPending = true
            }
        }
    }

    private fun saveMetricsToFirestore(
        steps: Int,
        calories: Int,
        distance: Double,
        activeMin: Int,
        lastResetDate: Timestamp? = null
    ) {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            Log.e(TAG, "saveMetricsToFirestore: User not authenticated, cannot save metrics.")
            return
        }

        viewModelScope.launch {
            try {
                val userUpdates = mutableMapOf<String, Any>(
                    "currentSteps" to steps,
                    "burnedCalories" to calories,
                    "distanceKm" to distance,
                    "activeMinutes" to activeMin
                )
                if (lastResetDate != null) {
                    userUpdates["lastStepsResetDate"] = lastResetDate
                }
                db.collection("users").document(userId).update(userUpdates).await()
                Log.v(TAG, "User metrics updated in Firestore: Steps=$steps, Calories=$calories, Distance=$distance, ActiveMin=$activeMin")

                val goalRef = db.collection("users").document(userId).collection("goals").document("steps")
                val existingGoalDoc = goalRef.get().await()

                if (existingGoalDoc.exists()) {
                    goalRef.update("currentProgress", steps).await()
                    Log.v(TAG, "Steps Goal currentProgress updated to $steps in Firestore.")
                } else {
                    val defaultGoal = _stepGoalObject.value!!.copy(
                        currentProgress = steps,
                        totalTarget = _stepGoalObject.value!!.totalTarget
                    )
                    goalRef.set(defaultGoal.toMap()).await()
                    Log.v(TAG, "Steps Goal document created with currentProgress $steps in Firestore.")
                }

            } catch (e: Exception) {
                Log.e(TAG, "Error updating metrics or goal in Firestore for user $userId: ${e.message}", e)
            }
        }
    }

    private fun resetStepsAndFirestore(newSteps: Int, newResetDate: Timestamp) {
        Log.d(TAG, "resetStepsAndFirestore: Resetting all metrics to 0 for a new day/manual reset.")
        _currentSteps.value = newSteps
        _burnedCalories.value = 0
        _distanceKm.value = 0.0
        _activeMinutes.value = 0

        _stepGoalObject.value = _stepGoalObject.value?.copy(currentProgress = newSteps)

        val userId = auth.currentUser?.uid
        if (userId == null) {
            Log.e(TAG, "resetStepsAndFirestore: User not authenticated, cannot reset steps in Firestore.")
            return
        }

        viewModelScope.launch {
            try {
                val userUpdates = mapOf(
                    "currentSteps" to newSteps,
                    "burnedCalories" to 0,
                    "distanceKm" to 0.0,
                    "activeMinutes" to 0,
                    "lastStepsResetDate" to newResetDate
                )
                db.collection("users").document(userId).update(userUpdates).await()
                Log.d(TAG, "resetStepsAndFirestore: User Firestore updated (steps=$newSteps, date=$newResetDate, other metrics reset).")

                val goalRef = db.collection("users").document(userId).collection("goals").document("steps")
                goalRef.update("currentProgress", newSteps).await()
                Log.d(TAG, "resetStepsAndFirestore: Steps Goal currentProgress reset to $newSteps in Firestore.")

                sensorOffsetAtLastDisplayedReset = lastRawSensorValue
                saveSensorOffsetToPrefs(sensorOffsetAtLastDisplayedReset)
                Log.d(TAG, "resetStepsAndFirestore: New sensorOffsetAtLastDisplayedReset (set by reset): $sensorOffsetAtLastDisplayedReset")
                initialOffsetSyncPending = false

                Toast.makeText(getApplication(), "Steps and metrics reset to 0.", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Log.e(TAG, "resetStepsAndFirestore: Error updating steps/goal in Firestore: ${e.message}", e)
                Toast.makeText(getApplication(), "Failed to reset steps: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // --- Public functions for UI interaction ---
    // VERIFIED: startTracking is defined here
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

    // VERIFIED: pauseTracking is defined here
    fun pauseTracking() {
        Log.d(TAG, "pauseTracking: Called. Current isTracking = ${_isTracking.value}")
        if (_isTracking.value == true) {
            _isTracking.value = false
            sensorManager?.unregisterListener(this)
            Log.d(TAG, "pauseTracking: Sensor listener unregistered.")
            Toast.makeText(getApplication(), "Step tracking paused", Toast.LENGTH_SHORT).show()
        }
    }

    fun resetSteps() {
        Log.d(TAG, "resetSteps: User initiated reset.")
        resetStepsAndFirestore(0, Timestamp.now())
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            if (it.sensor.type == Sensor.TYPE_STEP_COUNTER) {
                val totalStepsFromSensor = it.values[0].toInt()
                lastRawSensorValue = totalStepsFromSensor

                if (initialOffsetSyncPending) {
                    if (totalStepsFromSensor > 0) {
                        val loadedSteps = _currentSteps.value ?: 0
                        val newCalculatedOffset = totalStepsFromSensor - loadedSteps

                        if (newCalculatedOffset != sensorOffsetAtLastDisplayedReset || (sensorOffsetAtLastDisplayedReset == 0 && loadedSteps == 0)) {
                            sensorOffsetAtLastDisplayedReset = newCalculatedOffset
                            saveSensorOffsetToPrefs(sensorOffsetAtLastDisplayedReset)
                        }
                        initialOffsetSyncPending = false
                    }
                }

                val stepsSinceLastDisplayedReset = totalStepsFromSensor - sensorOffsetAtLastDisplayedReset
                val newCurrentSteps = stepsSinceLastDisplayedReset.coerceAtLeast(0)

                if (_currentSteps.value != newCurrentSteps) {
                    _currentSteps.value = newCurrentSteps
                    calculateAndSetAdditionalMetrics(newCurrentSteps)

                    _stepGoalObject.value = _stepGoalObject.value?.copy(currentProgress = newCurrentSteps)

                    saveMetricsToFirestore(
                        newCurrentSteps,
                        _burnedCalories.value ?: 0,
                        _distanceKm.value ?: 0.0,
                        _activeMinutes.value ?: 0
                    )
                }
            }
        }
    }

    private fun calculateAndSetAdditionalMetrics(steps: Int) {
        val calories = (steps * KCAL_PER_STEP).toInt()
        if (_burnedCalories.value != calories) {
            _burnedCalories.value = calories
        }

        val distanceMeters = steps * AVERAGE_STRIDE_LENGTH_METERS
        val distanceKilometers = distanceMeters / 1000.0
        val df = DecimalFormat("#.#")
        val formattedDistance = df.format(distanceKilometers).toDoubleOrNull() ?: 0.0
        if (_distanceKm.value != formattedDistance) {
            _distanceKm.value = formattedDistance
        }

        val activeMin = (steps / STEPS_PER_ACTIVE_MINUTE)
        if (_activeMinutes.value != activeMin) {
            _activeMinutes.value = activeMin
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Log if needed
    }

    override fun onCleared() {
        super.onCleared()
        sensorManager?.unregisterListener(this)
    }
}