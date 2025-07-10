package com.example.madcourseworkwellnest

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private val SPLASH_TIME_OUT: Long = 5000

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash) // Set the layout for this activity

        // Use a Handler to delay the opening of the next activity
        Handler(Looper.getMainLooper()).postDelayed({
            // This code block will be executed once the timer is over
            // Start your main activity (in this case, RegisterActivity)
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)

            // Close this activity
            finish()
        }, SPLASH_TIME_OUT)
    }
}