package com.example.madcourseworkwellnest.ui.notifications

import android.os.Bundle
import android.util.Log // Import for Log.d
import android.view.View
import android.widget.ImageView // Import for ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.madcourseworkwellnest.data.NotificationType
import com.example.madcourseworkwellnest.R

class NotificationsActivity : AppCompatActivity() {

    // Define a TAG for logging, conventionally the class name
    private val TAG = "NotificationsActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notifications)

        val recyclerView: RecyclerView = findViewById(R.id.recyclerViewNotifications)
        val noNotificationsMessage: TextView = findViewById(R.id.noNotificationsMessage)
        val backButton: ImageView = findViewById(R.id.backButton) // Find the back button

        recyclerView.layoutManager = LinearLayoutManager(this)

        // Prepare sample data (currently an empty list)
        val notifications = mutableListOf<NotificationType>()

        // To test with data, uncomment the following lines:
        /*
        notifications.add(NotificationType.Header("Today"))
        notifications.add(
            NotificationType.Follow(
                "Janiru Induwara",
                "10:32 AM",
                R.drawable.profile_janiru // Make sure these drawables exist in res/drawable
            )
        )
        notifications.add(NotificationType.Header("Yesterday"))
        notifications.add(
            NotificationType.Like(
                "Ashfaq Ahamed",
                "09:01 AM",
                R.drawable.profile_ashfaq // Make sure these drawables exist in res/drawable
            )
        )
        */

        if (notifications.isEmpty()) {
            recyclerView.visibility = View.GONE
            noNotificationsMessage.visibility = View.VISIBLE
        } else {
            recyclerView.visibility = View.VISIBLE
            noNotificationsMessage.visibility = View.GONE
            val adapter = NotificationAdapter(notifications)
            recyclerView.adapter = adapter
        }

        // Add the back button click listener
        backButton.setOnClickListener {
            //Log.d(TAG, "Back arrow clicked.")
            // Use onBackPressedDispatcher.onBackPressed() for modern back navigation
            onBackPressedDispatcher.onBackPressed()
        }
    }
}