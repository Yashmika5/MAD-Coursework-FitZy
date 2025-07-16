package com.example.madcourseworkwellnest

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.madcourseworkwellnest.data.models.User
import com.example.madcourseworkwellnest.ui.goals.MyGoalsActivity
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
    private lateinit var ivNotification: TextView
    private lateinit var tvMood: TextView
    private lateinit var moodIcon: ImageView

    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)  // Make sure activity_home.xml is set correctly



        // Initialize views
        tvDate = findViewById(R.id.tv_date)
        tvName = findViewById(R.id.tv_name)
        ivProfilePic = findViewById(R.id.iv_profile_pic)
        ivCalendar = findViewById(R.id.iv_calendar)
        ivNotification = findViewById(R.id.notificationCount)
        tvMood = findViewById(R.id.tvMood)
        moodIcon = findViewById(R.id.mood_icon)

        // Initialize Firestore
        db = Firebase.firestore

        // Fetch the user data from Firestore
        fetchUserData()

        // Set up click listeners for mood icons
        setupMoodIconListeners()

        // Set up Bottom Navigation listener
        val bottomNavigationView = findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(R.id.bottom_navigation)
        bottomNavigationView.selectedItemId = R.id.navigation_home  // Keep Home tab selected
        bottomNavigationView.setOnNavigationItemSelectedListener { item: MenuItem ->  // Specify type here
            when (item.itemId) {
                R.id.navigation_home -> {
                    // Stay on HomeActivity
                    return@setOnNavigationItemSelectedListener true
                }
                R.id.navigation_target -> {
                    // Navigate to MyGoalsActivity when 'Target' is clicked
                    val intent = Intent(this, MyGoalsActivity::class.java)
                    startActivity(intent)
                    overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
                    return@setOnNavigationItemSelectedListener true
                }
                else -> false
            }
        }
    }

    private fun fetchUserData() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid
        if (userId == null) {
            return
        }

        // Fetch user data from Firestore
        db.collection("users").document(userId)
            .get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    val user = document.toObject(User::class.java)
                    user?.let {
                        updateUI(it)
                    }
                }
            }
            .addOnFailureListener { exception ->
                // Handle any error fetching user data
            }
    }

    private fun updateUI(user: User) {
        val currentDate = SimpleDateFormat("EEE. dd MMM yyyy", Locale.getDefault()).format(Date())
        tvDate.text = currentDate
        tvName.text = "Hi, ${user.name}"

        // Load the user's profile picture using Glide
        if (user.profilePicUrl.isNotEmpty()) {
            Glide.with(this)
                .load(user.profilePicUrl)
                .into(ivProfilePic)
        }

        ivNotification.text = user.notificationCount.toString()

        // Set the mood and corresponding icon
        tvMood.text = user.currentMood
        when (user.currentMood) {
            "Happy" -> moodIcon.setImageResource(R.drawable.happyface_ic)
            "Neutral" -> moodIcon.setImageResource(R.drawable.neutralface_ic)
            "Sad" -> moodIcon.setImageResource(R.drawable.sadface_ic)
            "Angry" -> moodIcon.setImageResource(R.drawable.angryface_ic)
            else -> moodIcon.setImageResource(R.drawable.neutralface_ic)
        }
    }

    private fun setupMoodIconListeners() {
        findViewById<ImageView>(R.id.iv_happy).setOnClickListener {
            updateMood("Happy")
        }
        findViewById<ImageView>(R.id.iv_neutral).setOnClickListener {
            updateMood("Neutral")
        }
        findViewById<ImageView>(R.id.iv_sad).setOnClickListener {
            updateMood("Sad")
        }
        findViewById<ImageView>(R.id.iv_angry).setOnClickListener {
            updateMood("Angry")
        }
    }

    private fun updateMood(mood: String) {
        val userId = FirebaseAuth.getInstance().currentUser?.uid
        if (userId == null) {
            return
        }

        db.collection("users").document(userId)
            .update("currentMood", mood)
            .addOnSuccessListener {
                // Refresh user data after mood update
                fetchUserData()
            }
            .addOnFailureListener { exception ->
                // Handle any error updating mood
            }
    }
}
