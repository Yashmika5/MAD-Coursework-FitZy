package com.example.madcourseworkwellnest.ui.trackers

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import com.example.madcourseworkwellnest.R
import com.example.madcourseworkwellnest.HomeActivity // Import HomeActivity
import com.example.madcourseworkwellnest.ui.goals.MyGoalsActivity // Import MyGoalsActivity
import com.example.madcourseworkwellnest.ui.mentalHub.mentalHubHomeActivity
import com.example.madcourseworkwellnest.ui.trackers.steptracker.StepTrackerActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.card.MaterialCardView // Import MaterialCardView





class TrackersHomeActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_trackers) // Make sure this points to your layout

        // Set the title for the activity (optional)
        supportActionBar?.title = "Health Trackers" // Changed title to match layout

        // Initialize and set up Bottom Navigation
        val bottomNavigationView = findViewById<BottomNavigationView>(R.id.bottom_navigation)
        bottomNavigationView.selectedItemId = R.id.navigation_heart // Highlight 'Trackers'
        bottomNavigationView.setOnNavigationItemSelectedListener { item: MenuItem ->
            when (item.itemId) {
                R.id.navigation_home -> {
                    startActivity(Intent(this, HomeActivity::class.java))
                    // Add transition animations if desired
                    overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right)
                    finish() // Finish this activity to prevent it from stacking
                    true
                }
                R.id.navigation_target -> {
                    startActivity(Intent(this, MyGoalsActivity::class.java))
                    // Add transition animations if desired
                    overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
                    finish() // Finish this activity
                    true
                }
                R.id.navigation_heart -> {
                    // Already on this screen, do nothing or refresh if needed
                    true
                }
                R.id.navigation_brain -> { // New case for TrackersHomeActivity
                    val intent = Intent(this, mentalHubHomeActivity::class.java)
                    startActivity(intent)
                    overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
                    true
                }
                // Add cases for other navigation items if you have them
                else -> false
            }
        }

        // --- Tracker Card Click Listeners ---
        val stepTrackerCard: MaterialCardView = findViewById(R.id.stepTrackerCard)
        val waterTrackerCard: MaterialCardView = findViewById(R.id.waterTrackerCard)
        val sleepTrackerCard: MaterialCardView = findViewById(R.id.sleepTrackerCard)

        stepTrackerCard.setOnClickListener {
            val intent = Intent(this, StepTrackerActivity::class.java)
            startActivity(intent)
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left) // Optional: Add transition
        }

        waterTrackerCard.setOnClickListener {
           /* val intent = Intent(this, WaterTrackerActivity::class.java)
            startActivity(intent)
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left) // Optional: Add transition */
        }

        sleepTrackerCard.setOnClickListener {
          /*  val intent = Intent(this, SleepTrackerActivity::class.java)
            startActivity(intent)
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left) // Optional: Add transition */
        }
        // --- End Tracker Card Click Listeners ---
    }

    override fun onBackPressed() {
        super.onBackPressed()
        // Define animation for when back button is pressed
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right)
    }
}