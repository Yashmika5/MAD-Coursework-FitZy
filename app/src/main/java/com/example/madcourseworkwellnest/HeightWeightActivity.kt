package com.example.madcourseworkwellnest

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.madcourseworkwellnest.auth.LoginActivity
import com.google.firebase.firestore.FirebaseFirestore

class HeightWeightActivity : AppCompatActivity() {

    private lateinit var backButton: ImageView
    private lateinit var heightInput: EditText
    private lateinit var weightInput: EditText
    private lateinit var nextButton: Button

    private lateinit var db: FirebaseFirestore
    private var userId: String? = null // To store the UID passed from RegisterActivity

    private val TAG = "HeightWeightActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // IMPORTANT: If your layout file is named activity_main.xml, use R.layout.activity_main here.
        // If you created a new layout file specifically for this, name it e.g., activity_height_weight.xml
        setContentView(R.layout.activity_height_weight) // Assuming you name your layout activity_height_weight.xml

        // Initialize Firestore
        db = FirebaseFirestore.getInstance()

        // Retrieve the user ID passed from the previous activity
        userId = intent.getStringExtra("USER_ID")
        if (userId == null) {
            Log.e(TAG, "User ID not found. Cannot save height/weight data.")
            Toast.makeText(this, "Error: User session not found.", Toast.LENGTH_LONG).show()
            // Redirect to login if UID is missing
            val intent = Intent(this, LoginActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            finish()
            return
        } else {
            Log.d(TAG, "Received User ID: $userId")
        }

        // Initialize UI elements
        backButton = findViewById(R.id.backButton)
        heightInput = findViewById(R.id.heightInput)
        weightInput = findViewById(R.id.weightInput)
        nextButton = findViewById(R.id.nextButton)

        // Set listeners
        backButton.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        nextButton.setOnClickListener {
            saveHeightWeightAndNavigate()
        }
    }

    private fun saveHeightWeightAndNavigate() {
        val heightStr = heightInput.text.toString().trim()
        val weightStr = weightInput.text.toString().trim()

        if (heightStr.isEmpty()) {
            heightInput.error = "Height is required"
            heightInput.requestFocus()
            return
        }
        if (weightStr.isEmpty()) {
            weightInput.error = "Weight is required"
            weightInput.requestFocus()
            return
        }

        // Convert to numerical values
        val height = heightStr.toDoubleOrNull()
        val weight = weightStr.toDoubleOrNull()

        if (height == null || height <= 0) {
            heightInput.error = "Enter a valid height (e.g., 175)"
            heightInput.requestFocus()
            return
        }
        if (weight == null || weight <= 0) {
            weightInput.error = "Enter a valid weight (e.g., 70)"
            weightInput.requestFocus()
            return
        }

        // Disable button to prevent multiple clicks
        nextButton.isEnabled = false

        // Create a map for the data to update
        val userData = hashMapOf(
            "heightCm" to height,
            "weightKg" to weight
            // You can add other profile data here if collected later
        )

        // Update the existing user document in Firestore
        // The document ID is the user's UID
        userId?.let { uid ->
            db.collection("users").document(uid)
                .update(userData as Map<String, Any>) // Cast to Map<String, Any> for update
                .addOnSuccessListener {
                    Log.d(TAG, "Height and weight successfully updated for user: $uid")
                    Toast.makeText(this, "Height and Weight saved!", Toast.LENGTH_SHORT).show()

                    // Navigate to the main application activity
                    val intent = Intent(this, LoginActivity::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(intent)
                    finish() // Finish this activity
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Error updating height/weight for user $uid: ${e.message}", e)
                    Toast.makeText(this, "Failed to save data: ${e.message}", Toast.LENGTH_LONG).show()
                    nextButton.isEnabled = true // Re-enable button on failure
                }
        } ?: run {
            Toast.makeText(this, "Error: User not found.", Toast.LENGTH_LONG).show()
            nextButton.isEnabled = true
        }
    }
}