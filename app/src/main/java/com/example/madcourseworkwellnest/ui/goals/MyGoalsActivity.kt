package com.example.madcourseworkwellnest.ui.goals

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.madcourseworkwellnest.data.models.Goal
import com.example.madcourseworkwellnest.ui.goals.GoalsAdapter
import com.example.madcourseworkwellnest.HomeActivity
import com.example.madcourseworkwellnest.R
import com.example.madcourseworkwellnest.ui.mentalHub.mentalHubHomeActivity
import com.example.madcourseworkwellnest.ui.trackers.TrackersHomeActivity
import com.example.madcourseworkwellnest.utils.SessionManager // Assuming you use SessionManager
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MyGoalsActivity : AppCompatActivity() {

    private lateinit var goalsRecyclerView: RecyclerView
    private lateinit var goalsAdapter: GoalsAdapter
    private val goalsList = mutableListOf<Goal>()
    private val TAG = "MyGoalsActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mygoals)

        goalsRecyclerView = findViewById(R.id.goals_recycler_view)

        // Initialize adapter here, even if list is empty initially
        setupRecyclerView() // Call this before fetching data to ensure adapter is ready

        Log.d(TAG, "onCreate: Setting up goals data")
        fetchGoalsData() // Renamed for clarity, indicates fetching
        // setupGoalsData() // Old name

        val bottomNavigationView = findViewById<BottomNavigationView>(R.id.bottom_navigation)
        bottomNavigationView.selectedItemId = R.id.navigation_target // Keep Target tab selected
        bottomNavigationView.setOnNavigationItemSelectedListener { item ->
            when (item.itemId) {
                R.id.navigation_home -> {
                    val intent = Intent(this, HomeActivity::class.java)
                    startActivity(intent)
                    overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right)
                    return@setOnNavigationItemSelectedListener true
                }
                R.id.navigation_target -> {
                    return@setOnNavigationItemSelectedListener true
                }
                R.id.navigation_heart -> { // New case for TrackersHomeActivity
                    val intent = Intent(this, TrackersHomeActivity::class.java)
                    startActivity(intent)
                    overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
                    true
                }
                R.id.navigation_brain -> { // New case for TrackersHomeActivity
                    val intent = Intent(this, mentalHubHomeActivity::class.java)
                    startActivity(intent)
                    overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
                    true
                }
                else -> false
            }
        }
    }

    // Renamed for better clarity: this function fetches data
    private fun fetchGoalsData() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid
        Log.d(TAG, "User ID: $userId")

        if (userId.isNullOrEmpty()) {
            Log.e(TAG, "fetchGoalsData: User is not logged in")
            Toast.makeText(this, "Error: User is not logged in", Toast.LENGTH_SHORT).show()
            return
        }

        Log.d(TAG, "fetchGoalsData: Fetching goals for user: $userId")
        val db = FirebaseFirestore.getInstance()

        db.collection("users")
            .document(userId)
            .collection("goals")
            .get()
            .addOnSuccessListener { result ->
                Log.d(TAG, "fetchGoalsData: Successfully retrieved goals from Firestore")
                Log.d(TAG, "Raw Firestore data: ${result.documents}")

                goalsList.clear() // Clear existing data before adding new
                if (result.isEmpty) {
                    Log.d(TAG, "fetchGoalsData: No goals found for the user.")
                    Toast.makeText(this, "No goals found for this user.", Toast.LENGTH_SHORT).show()
                } else {
                    for (document in result) {
                        try {
                            val goal = document.toObject(Goal::class.java)
                            goalsList.add(goal)
                            // Log the 'isEnabled' status during parsing to verify
                            Log.d(TAG, "Parsed Goal: ${goal.title}, Enabled: ${goal.isEnabled}")
                        } catch (e: Exception) {
                            Log.e(TAG, "Error parsing goal data for document ${document.id}: ${e.message}", e)
                        }
                    }
                    // This is the crucial part: Notify adapter after all data is processed
                    goalsAdapter.notifyDataSetChanged()
                    Log.d(TAG, "fetchGoalsData: RecyclerView notified of data change.")
                }
            }
            .addOnFailureListener { exception ->
                Log.e(TAG, "fetchGoalsData: Error getting documents: ${exception.message}", exception)
                Toast.makeText(this, "Error getting documents: ${exception.message}", Toast.LENGTH_LONG).show()
            }
    }


    private fun setupRecyclerView() {
        // Always initialize the adapter here. It will start with an empty list,
        // and then data will be added by fetchGoalsData().
        goalsAdapter = GoalsAdapter(goalsList)
        goalsRecyclerView.adapter = goalsAdapter
        goalsRecyclerView.layoutManager = LinearLayoutManager(this)
        Log.d(TAG, "setupRecyclerView: RecyclerView and Adapter initialized.")
    }

    // Consider re-fetching data if activity resumes, to get the latest state
    override fun onResume() {
        super.onResume()
        Log.d(TAG, "onResume: Re-fetching goals data.")
        fetchGoalsData()
    }
}