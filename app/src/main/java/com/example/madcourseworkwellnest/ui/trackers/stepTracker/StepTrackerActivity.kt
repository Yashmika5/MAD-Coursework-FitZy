package com.example.madcourseworkwellnest.ui.trackers.steptracker

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import com.example.madcourseworkwellnest.R
import com.example.madcourseworkwellnest.HomeContainerActivity // Import HomeContainerActivity

class StepTrackerActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Set the content view to your step_tracker.xml layout
        setContentView(R.layout.activity_steptracker) // Ensure this matches your layout file name

        // Hide the default action bar if it's not needed (as you have a custom top bar)
        supportActionBar?.hide()

        // Find the back arrow ImageView
        val backArrow: ImageView = findViewById(R.id.back_arrow)

        // Set an OnClickListener for the back arrow
        backArrow.setOnClickListener {
            // Create an Intent to navigate back to HomeContainerActivity
            val intent = Intent(this, HomeContainerActivity::class.java)
            // Add flags to clear the activity stack and bring HomeContainerActivity to the front
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            // Optional: Add a transition animation for returning
            overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right)
            finish() // Finish this activity so it's removed from the back stack
        }

        // You would typically initialize other UI elements and logic for your step tracker here
        // For example, reading step data, updating progress, handling pause/reset buttons, etc.
    }

    // Handle the system back button press
    override fun onBackPressed() {
        super.onBackPressed() // Call the superclass method
        // Manually navigate back to HomeContainerActivity if you want a specific animation or behavior
        val intent = Intent(this, HomeContainerActivity::class.java)
        // Add flags to clear the activity stack and bring HomeContainerActivity to the front
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right)
        finish() // Finish this activity
    }
}
