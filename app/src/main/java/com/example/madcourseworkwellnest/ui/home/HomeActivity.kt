package com.example.madcourseworkwellnest

import android.os.Bundle
import android.util.Log
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.madcourseworkwellnest.data.models.User
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import java.text.SimpleDateFormat
import java.util.*

class HomeActivity : AppCompatActivity() {

    private lateinit var tvDate: TextView
    private lateinit var tvName: TextView
    private lateinit var ivProfilePic: ImageView
    private lateinit var ivCalendar: ImageView
    private lateinit var ivNotification: ImageView

    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        // Initialize views
        tvDate = findViewById(R.id.tv_date)
        tvName = findViewById(R.id.tv_name)
        ivProfilePic = findViewById(R.id.iv_profile_pic)
        ivCalendar = findViewById(R.id.iv_calendar)
        ivNotification = findViewById(R.id.iv_notification)

        // Initialize Firestore
        db = Firebase.firestore

        // Fetch the user data from Firestore
        fetchUserData()
    }

    private fun fetchUserData() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid
        if (userId == null) {
            Log.w("HomeActivity", "User is not logged in.")
            return
        }

        // Fetch user data from Firestore
        db.collection("users").document(userId)
            .get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    // Map the document to the User data class
                    val user = document.toObject(User::class.java)
                    user?.let {
                        // Update UI with user data
                        updateUI(it)
                    }
                } else {
                    Log.w("HomeActivity", "No user found.")
                }
            }
            .addOnFailureListener { exception ->
                Log.w("HomeActivity", "Error fetching user data", exception)
            }
    }

    private fun updateUI(user: User) {
        // Set the date (formatted)
        val currentDate = SimpleDateFormat("EEE. dd MMM yyyy", Locale.getDefault()).format(Date())
        tvDate.text = currentDate

        // Set the user's name
        tvName.text = "Hi, ${user.name}"

        // Load the user's profile picture using Glide
        if (user.profilePicUrl.isNotEmpty()) {
            Glide.with(this)
                .load(user.profilePicUrl)
                .into(ivProfilePic)
        }

        // Set the notification count
       // ivNotification.text = user.notificationCount.toString()

        // Optionally, set any other user-related data, such as mood, etc.
        // For example:
        // tvMood.text = user.currentMood

        // You can also manage visibility of the calendar icon or other UI elements here
        // if user data requires it.
    }
}
