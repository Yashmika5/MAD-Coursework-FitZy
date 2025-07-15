package com.example.madcourseworkwellnest

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.madcourseworkwellnest.auth.LoginActivity
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore // Import Firestore

class PendingVerificationActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore // Initialize Firestore
    private lateinit var backButton: ImageView
    private lateinit var resendEmailButton: MaterialButton // Changed to MaterialButton if using
    private lateinit var backToSignInButton: MaterialButton // Changed to MaterialButton if using
    private lateinit var checkVerificationButton: MaterialButton // NEW: Button to check status
    private lateinit var emailAddressTextView: TextView

    private val TAG = "PendingVerification"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pending_verification)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance() // Initialize Firestore

        backButton = findViewById(R.id.backButton)
        resendEmailButton = findViewById(R.id.resendEmailButton)
        backToSignInButton = findViewById(R.id.backToSignInButton)
        emailAddressTextView = findViewById(R.id.emailAddressTextView)
        checkVerificationButton = findViewById(R.id.checkVerificationButton) // Initialize the new button


        val userEmail = intent.getStringExtra("USER_EMAIL")
        userEmail?.let {
            emailAddressTextView.text = it
        }

        backButton.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        resendEmailButton.setOnClickListener {
            val user = auth.currentUser
            if (user != null) {
                sendVerificationEmail(user)
            } else {
                Toast.makeText(this, "User not found. Please sign in again.", Toast.LENGTH_SHORT).show()
                navigateToLogin()
            }
        }

        backToSignInButton.setOnClickListener {
            navigateToLogin()
        }

        // NEW: Set click listener for the check verification button
        checkVerificationButton.setOnClickListener {
            checkEmailVerificationStatus()
        }
    }

    // Removed onResume() automatic check

    private fun checkEmailVerificationStatus() {
        val user = auth.currentUser
        if (user == null) {
            Toast.makeText(this, "No user signed in. Please sign in.", Toast.LENGTH_SHORT).show()
            navigateToLogin()
            return
        }

        // Reload the user's data to get the latest email verification status
        user.reload()
            .addOnCompleteListener { reloadTask ->
                if (reloadTask.isSuccessful) {
                    // After reload, check user.isEmailVerified
                    if (user.isEmailVerified) {
                        Log.d(TAG, "Email successfully verified after check button click!")
                        Toast.makeText(this, "Email verified successfully!", Toast.LENGTH_SHORT).show()

                        // Update Firestore with verification status
                        updateEmailVerificationStatus(user.uid, true)

                        // Navigate to VerifiedActivity
                        val intent = Intent(this, VerifiedActivity::class.java)
                        intent.putExtra("USER_ID", user.uid) // Pass UID if needed
                        startActivity(intent)
                        finish() // Finish PendingVerificationActivity
                    } else {
                        Log.d(TAG, "Email still not verified after check button click.")
                        Toast.makeText(this, "Email is not yet verified. Please check your inbox.", Toast.LENGTH_LONG).show()
                    }
                } else {
                    Log.e(TAG, "Failed to reload user for verification check: ${reloadTask.exception?.message}")
                    Toast.makeText(this, "Failed to check verification status. Please try again.", Toast.LENGTH_SHORT).show()
                }
            }
    }

    private fun sendVerificationEmail(user: FirebaseUser) {
        // You'll need to pass the ActionCodeSettings here if you're using Dynamic Links
        // Make sure your RegisterActivity also passes ActionCodeSettings
        val actionCodeSettings = com.google.firebase.auth.ActionCodeSettings.newBuilder()
            .setAndroidPackageName(
                "com.example.madcourseworkwellnest", // Your app's package name
                true, // True if you want to install the app if not already installed
                "1" // The minimum version of the app to install (optional)
            )
            .setHandleCodeInApp(true) // Crucial for app to handle the link
            .setUrl("https://yourapp.com/verify") // Your custom deep link URL for verification
            .build()


        user.sendEmailVerification(actionCodeSettings) // Pass actionCodeSettings
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Log.d(TAG, "Verification email resent to ${user.email}")
                    Toast.makeText(this, "Verification email sent again. Check your inbox.", Toast.LENGTH_LONG).show()
                } else {
                    Log.e(TAG, "Failed to resend verification email: ${task.exception?.message}", task.exception)
                    Toast.makeText(this, "Failed to resend verification email: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                }
            }
    }

    private fun navigateToLogin() {
        auth.signOut() // Sign out the user if they go back to sign in
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    private fun updateEmailVerificationStatus(uid: String, isVerified: Boolean) {
        val userRef = db.collection("users").document(uid)

        userRef.update("isEmailVerified", isVerified)
            .addOnSuccessListener {
                Log.d(TAG, "Firestore: Email verification status updated for UID: $uid")
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Firestore: Error updating email verification status for UID: $uid", e)
            }
    }
}