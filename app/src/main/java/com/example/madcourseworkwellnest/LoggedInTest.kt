// com.example.madcourseworkwellnest.LoggedInTest.kt
package com.example.madcourseworkwellnest

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.madcourseworkwellnest.auth.LoginActivity
import com.example.madcourseworkwellnest.utils.SessionManager

class LoggedInTest : AppCompatActivity() {

    private lateinit var sessionManager: SessionManager
    private lateinit var welcomeTextView: TextView
    private lateinit var logoutButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        sessionManager = SessionManager(applicationContext)

        welcomeTextView = findViewById(R.id.welcomeTextView)
        logoutButton = findViewById(R.id.logoutButton)

        val userId = sessionManager.getUserId()
        welcomeTextView.text = "Welcome, ${userId ?: "Guest"}!"

        logoutButton.setOnClickListener {
            sessionManager.logoutUser()
            val intent = Intent(this, LoginActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            finish()
        }
    }
}