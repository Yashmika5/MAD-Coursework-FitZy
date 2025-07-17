package com.example.madcourseworkwellnest

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.enableEdgeToEdge // Keeping this as it's useful for modern Android UI
import androidx.appcompat.app.AppCompatActivity
import com.example.madcourseworkwellnest.auth.LoginActivity

// Uncomment these if you are manually handling window insets in the target activity
// import androidx.core.view.ViewCompat
// import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {
    // Define the time for which the splash screen will be displayed (in milliseconds)
    private val SPLASH_TIME_OUT: Long = 5000

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Enable edge-to-edge display for a modern look, applies to the whole app if set here.
        // It's good practice to call this early.
        enableEdgeToEdge()

        // Set the layout for this activity to display the splash screen
        setContentView(R.layout.activity_splash) // Assuming you have an activity_splash.xml

        // Use a Handler to introduce a delay before navigating to the next activity.
        // Looper.getMainLooper() ensures the delay runs on the main UI thread.
        Handler(Looper.getMainLooper()).postDelayed({
            // After the splash screen, navigate to the LoginActivity.
            // From LoginActivity, you'd then go to your main authenticated activity
            // (e.g., the one containing the Step Tracker).
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)

            // Finish the current MainActivity (splash screen) so the user cannot
            // navigate back to it using the back button.
            finish()
        }, SPLASH_TIME_OUT) // The delay duration defined by SPLASH_TIME_OUT
    }
}