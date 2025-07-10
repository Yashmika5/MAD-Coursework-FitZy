package com.example.madcourseworkwellnest

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

class LoginActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        // Here you can start other activities if needed
        // For example, if you want to navigate to another activity:
        // val intent = Intent(this, AnotherActivity::class.java)
        // startActivity(intent)
    }
}