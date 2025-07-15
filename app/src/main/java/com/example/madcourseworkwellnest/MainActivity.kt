package com.example.madcourseworkwellnest

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.example.madcourseworkwellnest.auth.LoginActivity

// import androidx.core.view.ViewCompat
// import androidx.core.view.WindowInsetsCompat // Uncomment if enableEdgeToEdge() is truly needed elsewhere and manually implemented

class MainActivity : AppCompatActivity() {
    // Define the time for which the splash screen will be displayed (in milliseconds)
    private val SPLASH_TIME_OUT: Long = 5000

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Set the layout for this activity to display the splash screen
        setContentView(R.layout.activity_splash)

        // Use a Handler to introduce a delay before navigating to the next activity.
        // Looper.getMainLooper() ensures the delay runs on the main UI thread.
        Handler(Looper.getMainLooper()).postDelayed({
            // Create an Intent to start the LoginActivity after the splash screen delay.
            // This is the entry point for user authentication.
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)

            // Finish the current MainActivity (splash screen) so the user cannot
            // navigate back to it using the back button.
            finish()
        }, SPLASH_TIME_OUT) // The delay duration defined by SPLASH_TIME_OUT
    }
}