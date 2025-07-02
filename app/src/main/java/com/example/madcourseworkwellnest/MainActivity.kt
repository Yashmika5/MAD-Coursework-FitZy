package com.example.madcourseworkwellnest

import android.os.Bundle
import androidx.activity.enableEdgeToEdge // This enables full-screen drawing
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge() // Call this before setContentView9885
        setContentView(R.layout.activity_steptracker) // Make sure this points to your layout file (which should have the Step Tracker UI)

        // This listener applies padding to your main view to avoid content being obscured
        // by system bars (like the notification bar and navigation bar).
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.steptracker)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets // Return the insets so they can be consumed further
        }
    }
}