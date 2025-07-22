package com.example.madcourseworkwellnest.ui.trackers.waterTracker // Adjust to your package structure

import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions // Import SetOptions for merging data
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.madcourseworkwellnest.R

class WaterTrackerActivity : AppCompatActivity() {

    private lateinit var backArrow: ImageView
    private lateinit var currentWaterAmount: TextView // This will show total consumed
    private lateinit var targetWaterAmount: TextView // This will show daily goal
    private lateinit var percentageComplete: TextView
    private lateinit var button150ml: Button
    private lateinit var button250ml: Button
    private lateinit var button500ml: Button
    private lateinit var minusButton: ImageButton
    private lateinit var currentQuantity: TextView // This will show the quantity to add/subtract
    private lateinit var plusButton: ImageButton
    private lateinit var resetDayButton: Button

    // New: Reference to your custom circular progress bar
    private lateinit var circularProgressBar: CircularProgressBar

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private var totalWaterConsumedMl: Int = 0 // User's total water intake for the day
    private var dailyWaterGoalMl: Int = 2000 // Default goal, can be fetched from User model
    private var quantityToModifyMl: Int = 250 // The quantity shown between plus/minus, default to 250ml

    private val TAG = "WaterTrackerActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_watertracker) // Your layout file for the water tracker

        // Initialize Firebase
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        // Initialize UI elements
        backArrow = findViewById(R.id.backArrow)
        currentWaterAmount = findViewById(R.id.currentWaterAmount)
        targetWaterAmount = findViewById(R.id.targetWaterAmount)
        percentageComplete = findViewById(R.id.percentageComplete)
        button150ml = findViewById(R.id.button150ml)
        button250ml = findViewById(R.id.button250ml)
        button500ml = findViewById(R.id.button500ml)
        minusButton = findViewById(R.id.minusButton)
        currentQuantity = findViewById(R.id.currentQuantity) // This will show the quantity to add/subtract
        plusButton = findViewById(R.id.plusButton)
        resetDayButton = findViewById(R.id.resetDayButton)

        // New: Initialize circularProgressBar
        circularProgressBar = findViewById(R.id.circularProgressBar)


        // Set initial quantity to modify display and highlight the default button
        currentQuantity.text = "${quantityToModifyMl}ml"
        highlightQuickAddButton(quantityToModifyMl)


        // Set listeners for back arrow
        backArrow.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        // Set listeners for quick add buttons (they set quantityToModifyMl)
        button150ml.setOnClickListener {
            quantityToModifyMl = 150
            currentQuantity.text = "${quantityToModifyMl}ml"
            highlightQuickAddButton(150)
        }
        button250ml.setOnClickListener {
            quantityToModifyMl = 250
            currentQuantity.text = "${quantityToModifyMl}ml"
            highlightQuickAddButton(250)
        }
        button500ml.setOnClickListener {
            quantityToModifyMl = 500
            currentQuantity.text = "${quantityToModifyMl}ml"
            highlightQuickAddButton(500)
        }

        // Set listeners for plus/minus buttons (they apply quantityToModifyMl to total)
        plusButton.setOnClickListener {
            addWater(quantityToModifyMl)
        }

        minusButton.setOnClickListener {
            removeWater(quantityToModifyMl)
        }

        resetDayButton.setOnClickListener {
            resetWaterIntakeForToday()
        }

        // Load user's water goal and current water intake when activity starts
        fetchUserDataAndWaterGoal() // This will now fetch from the new path
        fetchCurrentWaterIntake()
    }

    private fun fetchUserDataAndWaterGoal() {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            Log.e(TAG, "User not logged in. Cannot fetch water goal.")
            Toast.makeText(this, "User not logged in.", Toast.LENGTH_SHORT).show()
            return
        }

        db.collection("users").document(userId)
            .collection("goals").document("water")
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val userWaterGoal = document.getLong("totalTarget")?.toInt()
                    if (userWaterGoal != null && userWaterGoal > 0) {
                        dailyWaterGoalMl = userWaterGoal
                        Log.d(TAG, "Fetched daily water goal: $dailyWaterGoalMl ml")
                    } else {
                        Log.d(TAG, "Water goal 'totalTarget' not set or invalid in user goals document. Using default.")
                    }

                    // Also fetch currentProgress from goals/water document
                    val currentProgress = document.getLong("currentProgress")?.toInt()
                    if (currentProgress != null) {
                        totalWaterConsumedMl = currentProgress // Initialize totalWaterConsumedMl with current progress
                        Log.d(TAG, "Fetched current progress from goals: $totalWaterConsumedMl ml")
                    } else {
                        Log.d(TAG, "Current progress not found in goals/water. Initializing to 0 if no daily record.")
                        // If currentProgress is not found in goals, and fetchCurrentWaterIntake()
                        // hasn't run yet, totalWaterConsumedMl might still be 0, which is fine.
                        // The fetchCurrentWaterIntake() will override this if a daily record exists.
                    }
                } else {
                    Log.d(TAG, "Water goals document does not exist for UID: $userId or water goal not set.")
                }
                updateUI() // Update UI after goal and potentially current progress is fetched
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error fetching user water goal from goals collection: ${e.message}", e)
                Toast.makeText(this, "Error fetching water goal.", Toast.LENGTH_SHORT).show()
                updateUI() // Update UI even on failure to show default values
            }
    }


    private fun fetchCurrentWaterIntake() {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            Log.e(TAG, "User not logged in. Cannot fetch water intake.")
            Toast.makeText(this, "User not logged in.", Toast.LENGTH_SHORT).show()
            return
        }

        val todayDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        db.collection("users").document(userId)
            .collection("water_intake").document(todayDate)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    // This is the daily record. It should take precedence for the 'totalWaterConsumedMl' for the day.
                    totalWaterConsumedMl = document.getLong("amount_ml")?.toInt() ?: 0
                    Log.d(TAG, "Fetched total water consumed for today: $totalWaterConsumedMl ml")
                } else {
                    // If no daily record exists, ensure totalWaterConsumedMl is consistent with goals/water/currentProgress
                    // This scenario is handled by fetching currentProgress in fetchUserDataAndWaterGoal
                    Log.d(TAG, "No specific daily water intake record for today. Retaining progress from goals if set, else 0.")
                    // If no daily record, and goals currentProgress was 0, then totalWaterConsumedMl remains 0.
                }
                updateUI() // Always update UI after attempting to fetch
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error fetching water intake: ${e.message}", e)
                Toast.makeText(this, "Error fetching water intake.", Toast.LENGTH_SHORT).show()
                // totalWaterConsumedMl will retain its value fetched from goals/water/currentProgress, or default to 0.
                updateUI()
            }
    }

    private fun addWater(amount: Int) {
        val newIntake = totalWaterConsumedMl + amount
        updateWaterIntakeInFirestore(newIntake)
    }

    private fun removeWater(amount: Int) {
        // Ensure water intake doesn't go below zero
        val newIntake = maxOf(0, totalWaterConsumedMl - amount)
        updateWaterIntakeInFirestore(newIntake)
    }

    private fun resetWaterIntakeForToday() {
        updateWaterIntakeInFirestore(0) // Set total intake to 0
        Toast.makeText(this, "Water intake for today reset.", Toast.LENGTH_SHORT).show()
    }

    private fun updateWaterIntakeInFirestore(newAmount: Int) {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            Log.e(TAG, "User not logged in. Cannot update water intake.")
            Toast.makeText(this, "User not logged in.", Toast.LENGTH_SHORT).show()
            return
        }

        val todayDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val waterIntakeRef = db.collection("users").document(userId)
            .collection("water_intake").document(todayDate)

        val waterGoalsRef = db.collection("users").document(userId)
            .collection("goals").document("water") // Reference to the goals/water document

        totalWaterConsumedMl = newAmount // Update the local variable before sending to Firestore

        // 1. Update the daily water intake record
        val dailyWaterData = hashMapOf(
            "amount_ml" to totalWaterConsumedMl,
            "last_updated" to Timestamp.now()
        )

        waterIntakeRef.set(dailyWaterData) // set() will create or overwrite the document
            .addOnSuccessListener {
                Log.d(TAG, "Daily water intake successfully updated to $totalWaterConsumedMl ml")
                updateUI() // Update UI after successful Firestore write
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error updating daily water intake: ${e.message}", e)
                Toast.makeText(this, "Failed to update daily water intake.", Toast.LENGTH_SHORT).show()
            }

        // 2. Also update the currentProgress in the goals/water document
        val goalProgressData = hashMapOf(
            "currentProgress" to totalWaterConsumedMl,
            "lastProgressUpdate" to Timestamp.now() // Optional: add a timestamp for when progress was last updated
        )

        // Use SetOptions.merge() to only update "currentProgress" without overwriting other fields in "water" document
        waterGoalsRef.set(goalProgressData, SetOptions.merge())
            .addOnSuccessListener {
                Log.d(TAG, "User water goal currentProgress successfully updated to $totalWaterConsumedMl ml")
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error updating user water goal currentProgress: ${e.message}", e)
                Toast.makeText(this, "Failed to update water goal progress.", Toast.LENGTH_SHORT).show()
            }
    }

    private fun updateUI() {
        // Update current water amount (total consumed)
        currentWaterAmount.text = "${totalWaterConsumedMl}ml"

        // Update target water amount (daily goal)
        targetWaterAmount.text = "of ${dailyWaterGoalMl}ml"

        // Calculate percentage complete
        val percentage = if (dailyWaterGoalMl > 0) {
            ((totalWaterConsumedMl.toDouble() / dailyWaterGoalMl) * 100).toInt()
        } else {
            0
        }
        percentageComplete.text = "$percentage% complete"

        // Update the custom circular progress bar
        circularProgressBar.setProgress(percentage)
    }

    // Helper function to update button appearance
    private fun highlightQuickAddButton(selectedAmount: Int) {
        // Reset all buttons to default white background
        button150ml.setBackgroundResource(com.example.madcourseworkwellnest.R.drawable.button_background_white_rounded)
        button150ml.setTextColor(resources.getColor(com.example.madcourseworkwellnest.R.color.black, theme))
        button250ml.setBackgroundResource(com.example.madcourseworkwellnest.R.drawable.button_background_white_rounded)
        button250ml.setTextColor(resources.getColor(com.example.madcourseworkwellnest.R.color.black, theme))
        button500ml.setBackgroundResource(com.example.madcourseworkwellnest.R.drawable.button_background_white_rounded)
        button500ml.setTextColor(resources.getColor(com.example.madcourseworkwellnest.R.color.black, theme))

        // Highlight the selected button with blue background
        when (selectedAmount) {
            150 -> {
                button150ml.setBackgroundResource(com.example.madcourseworkwellnest.R.drawable.button_background_blue_rounded)
                button150ml.setTextColor(resources.getColor(android.R.color.white, theme))
            }
            250 -> {
                button250ml.setBackgroundResource(com.example.madcourseworkwellnest.R.drawable.button_background_blue_rounded)
                button250ml.setTextColor(resources.getColor(android.R.color.white, theme))
            }
            500 -> {
                button500ml.setBackgroundResource(com.example.madcourseworkwellnest.R.drawable.button_background_blue_rounded)
                button500ml.setTextColor(resources.getColor(android.R.color.white, theme))
            }
        }
    }
}