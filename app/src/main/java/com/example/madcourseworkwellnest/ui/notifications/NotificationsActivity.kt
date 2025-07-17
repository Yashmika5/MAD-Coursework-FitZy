package com.example.madcourseworkwellnest.ui.notifications

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.madcourseworkwellnest.ui.notifications.NotificationAdapter
import com.example.madcourseworkwellnest.data.NotificationType
import com.example.madcourseworkwellnest.R

class NotificationsActivity : AppCompatActivity() { // FIX 1: Extend AppCompatActivity
    override fun onCreate(savedInstanceState: Bundle?) { // FIX 2: Add 'override' keyword
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notifications) // FIX 3: Ensure R is accessible (usually automatic)

        // Find the RecyclerView
        val recyclerView: RecyclerView = findViewById(R.id.recyclerViewNotifications)

        // Set up the LinearLayoutManager
        recyclerView.layoutManager = LinearLayoutManager(this)

        // Prepare sample data
        val notifications = mutableListOf<NotificationType>()

        // Today's notifications
        notifications.add(NotificationType.Header("Today"))
        notifications.add(
            NotificationType.Follow(
                "Janiru Induwara",
                "10:32 AM",
                R.drawable.profile_janiru // Make sure these drawables exist in res/drawable
            )
        )

        // Yesterday's notifications
        notifications.add(NotificationType.Header("Yesterday"))
        notifications.add(
            NotificationType.Follow(
                "Visal Lochana",
                "03:45 PM",
                R.drawable.profile_visal // Make sure these drawables exist in res/drawable
            )
        )
        notifications.add(
            NotificationType.Like(
                "Ashfaq Ahamed",
                "09:01 AM",
                R.drawable.profile_ashfaq // Make sure these drawables exist in res/drawable
            )
        )

        // Create and set the adapter
        val adapter = NotificationAdapter(notifications)
        recyclerView.adapter = adapter
    }
}