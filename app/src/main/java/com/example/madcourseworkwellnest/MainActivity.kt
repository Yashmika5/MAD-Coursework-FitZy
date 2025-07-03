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
        // Setting the bottom sheet layout directly as the main activity's content view.
        // WARNING: This will NOT behave like a typical BottomSheetDialogFragment overlay.
        // It will just be the main layout of this activity.
        setContentView(R.layout.bottom_sheet_meditation_leave)

        // Apply window insets to the root layout of the bottom sheet
        // (assuming 'meditation_leave' is the ID of the root ConstraintLayout in bottom_sheet_meditation_leave.xml)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.meditation_leave)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }
}