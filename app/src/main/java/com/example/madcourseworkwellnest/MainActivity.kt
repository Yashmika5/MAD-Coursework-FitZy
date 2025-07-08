package com.example.madcourseworkwellnest

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
feature/HomeScreen
        setContentView(R.layout.activity_mygoals)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.mygoals)) { v, insets ->

        setContentView(R.layout.activity_verify_email)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.verify)) { v, insets ->
develop2
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }
}