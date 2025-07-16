package com.example.madcourseworkwellnest

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import com.example.madcourseworkwellnest.auth.HeightWeightActivity
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth

class VerifiedActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var nextButton: MaterialButton
    private lateinit var backButton: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_done_verification)

        auth = FirebaseAuth.getInstance()

        nextButton = findViewById(R.id.nextButton)
        backButton = findViewById(R.id.backButton)

        val userId = intent.getStringExtra("USER_ID")

        nextButton.setOnClickListener {
            // Navigate to HeightWeightActivity
            val intent = Intent(this, HeightWeightActivity::class.java)
            intent.putExtra("USER_ID", userId) // Pass the user ID if needed
            startActivity(intent)
            finish() // Finish VerifiedActivity
        }

        backButton.setOnClickListener {
            // As discussed, for a 'Verified' screen, typically we don't want to go back
            // to the registration flow. This effectively acts like pressing the 'Next' button
            // but is less intuitive for a 'back' button.
            // Consider if this backButton should just be hidden or lead to a different part of the app.
            // If it should *not* go back to the previous activity in the stack,
            // then it should also navigate forward or be disabled.
            val intent = Intent(this, HeightWeightActivity::class.java) // Go to HeightWeight or main app
            intent.putExtra("USER_ID", userId)
            startActivity(intent)
            finish()
        }
    }

    // THIS IS THE OVERRIDDEN METHOD IN QUESTION
    override fun onBackPressed() {
        super.onBackPressed()
        // Option 1: Force navigation forward after verification.
        // In this scenario, you explicitly *do not* want to go back in the stack.
        // The lint warning here is a reminder that you're deliberately bypassing
        // the default back behavior. This is often acceptable for "completion" screens.
        val userId = auth.currentUser?.uid
        val intent = Intent(this, HeightWeightActivity::class.java)
        intent.putExtra("USER_ID", userId)
        startActivity(intent)
        finish() // Ensure this activity is removed from the back stack.
    }
}