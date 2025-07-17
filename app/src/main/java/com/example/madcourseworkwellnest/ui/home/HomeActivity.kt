package com.example.madcourseworkwellnest

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.example.madcourseworkwellnest.data.models.Goal
import com.example.madcourseworkwellnest.data.models.User
import com.example.madcourseworkwellnest.ui.goals.MyGoalsActivity
import com.example.madcourseworkwellnest.ui.mentalHub.mentalHubHomeActivity
import com.example.madcourseworkwellnest.ui.trackers.TrackersHomeActivity // Import the new activity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.mikhaellopez.circularprogressbar.CircularProgressBar
import java.text.SimpleDateFormat
import java.util.*

class HomeActivity : AppCompatActivity() {

    // UI elements for the header and mood tracker
    private lateinit var tvDate: TextView
    private lateinit var tvName: TextView
    private lateinit var ivProfilePic: ImageView
    private lateinit var ivCalendar: ImageView
    private lateinit var ivNotification: TextView
    private lateinit var tvMood: TextView
    private lateinit var moodIcon: ImageView
    private lateinit var tvViewAll: TextView // Added for "View All" TextView

    // UI elements for the wellness cards (Step, Water, Sleep)
    private lateinit var wellnessStepsCard: View
    private lateinit var wellnessWaterCard: View
    private lateinit var wellnessSleepCard: View

    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        // Initialize Firebase
        db = Firebase.firestore
        auth = FirebaseAuth.getInstance()

        // Initialize views for the header and mood tracker
        tvDate = findViewById(R.id.tv_date)
        tvName = findViewById(R.id.tv_name)
        ivProfilePic = findViewById(R.id.iv_profile_pic)
        ivCalendar = findViewById(R.id.iv_calendar)
        ivNotification = findViewById(R.id.notificationCount)
        tvMood = findViewById(R.id.tvMood)
        moodIcon = findViewById(R.id.mood_icon)
        tvViewAll = findViewById(R.id.tv_view_all) // Initialize tvViewAll

        // Initialize references to the included wellness card layouts
        wellnessStepsCard = findViewById(R.id.wellness_steps)
        wellnessWaterCard = findViewById(R.id.wellness_water)
        wellnessSleepCard = findViewById(R.id.wellness_sleep)

        // Fetch user data (for header and mood)
        fetchUserData()

        // Set up click listeners for mood icons
        setupMoodIconListeners()

        // Set up the "View All" click listener
        tvViewAll.setOnClickListener {
            val intent = Intent(this, MyGoalsActivity::class.java)
            startActivity(intent)
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
        }

        // Set up Bottom Navigation listener
        val bottomNavigationView = findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(R.id.bottom_navigation)
        bottomNavigationView.selectedItemId = R.id.navigation_home
        bottomNavigationView.setOnNavigationItemSelectedListener { item: MenuItem ->
            when (item.itemId) {
                R.id.navigation_home -> {
                    true
                }
                R.id.navigation_target -> {
                    val intent = Intent(this, MyGoalsActivity::class.java)
                    startActivity(intent)
                    overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
                    true
                }
                R.id.navigation_heart -> { // New case for TrackersHomeActivity
                    val intent = Intent(this, TrackersHomeActivity::class.java)
                    startActivity(intent)
                    overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
                    true
                }
                R.id.navigation_brain -> { // New case for TrackersHomeActivity
                    val intent = Intent(this, mentalHubHomeActivity::class.java)
                    startActivity(intent)
                    overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
                    true
                }
                else -> false
            }
        }

        // Fetch and display wellness data for the cards
        fetchWellnessDataForCards()
    }

    // --- Functions for Header and Mood Tracker ---

    private fun fetchUserData() {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            return
        }

        db.collection("users").document(userId)
            .get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    val user = document.toObject(User::class.java)
                    user?.let {
                        updateHeaderAndMoodUI(it)
                    }
                }
            }
            .addOnFailureListener { exception ->
                android.util.Log.e("HomeActivity", "Error fetching user data: ${exception.message}")
            }
    }

    private fun updateHeaderAndMoodUI(user: User) {
        val currentDate = SimpleDateFormat("EEE. dd MMM yyyy", Locale.getDefault()).format(Date())
        tvDate.text = currentDate
        tvName.text = "Hi, ${user.name}"

        if (user.profilePicUrl.isNotEmpty()) {
            Glide.with(this)
                .load(user.profilePicUrl)
                .into(ivProfilePic)
        } else {
            ivProfilePic.setImageResource(R.drawable.defaultpfp)
        }

        ivNotification.text = user.notificationCount.toString()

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
        val userId = auth.currentUser?.uid
        if (userId == null) {
            return
        }

        db.collection("users").document(userId)
            .update("currentMood", mood)
            .addOnSuccessListener {
                fetchUserData()
            }
            .addOnFailureListener { exception ->
                android.util.Log.e("HomeActivity", "Error updating mood: ${exception.message}")
            }
    }

    // --- Functions for Wellness Cards ---

    private fun fetchWellnessDataForCards() {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            android.util.Log.e("HomeActivity", "User not logged in to fetch wellness data for cards. Cannot proceed.")
            wellnessStepsCard.visibility = View.GONE
            wellnessWaterCard.visibility = View.GONE
            wellnessSleepCard.visibility = View.GONE
            return
        }

        android.util.Log.d("HomeActivity", "Fetching wellness data for cards for user: $userId")
        fetchSingleWellnessItem(userId, "steps", wellnessStepsCard)
        fetchSingleWellnessItem(userId, "water", wellnessWaterCard)
        fetchSingleWellnessItem(userId, "sleep", wellnessSleepCard)
    }

    private fun fetchSingleWellnessItem(userId: String, goalId: String, cardView: View) {
        db.collection("users")
            .document(userId)
            .collection("goals")
            .document(goalId)
            .get()
            .addOnSuccessListener { documentSnapshot ->
                if (documentSnapshot.exists()) {
                    val goal = documentSnapshot.toObject(Goal::class.java)
                    if (goal != null && goal.isEnabled) {
                        android.util.Log.d("HomeActivity", "Successfully fetched and parsed $goalId data: $goal")
                        updateWellnessCardUI(cardView, goal)
                        cardView.visibility = View.VISIBLE
                    } else {
                        android.util.Log.d("HomeActivity", "Wellness item '$goalId' not found or is not enabled for user $userId. Hiding card.")
                        cardView.visibility = View.GONE
                    }
                } else {
                    android.util.Log.d("HomeActivity", "Document for wellness item '$goalId' does not exist in Firestore for user $userId. Hiding card.")
                    cardView.visibility = View.GONE
                }
            }
            .addOnFailureListener { e ->
                android.util.Log.e("HomeActivity", "Error fetching wellness data for '$goalId': ${e.message}", e)
                cardView.visibility = View.GONE
            }
    }

    private fun updateWellnessCardUI(cardView: View, goal: Goal) {
        val tvWellnessType: TextView = cardView.findViewById(R.id.tv_wellness_type)
        val circularProgressBar: CircularProgressBar = cardView.findViewById(R.id.circular_progress_bar)
        val ivWellnessIcon: ImageView = cardView.findViewById(R.id.iv_wellness_icon)
        val tvWellnessValue: TextView = cardView.findViewById(R.id.tv_wellness_value)

        tvWellnessType.text = goal.title

        val progressPercentage = if (goal.totalTarget > 0) {
            ((goal.currentProgress.toFloat() / goal.totalTarget) * 100).toInt()
        } else {
            0
        }
        circularProgressBar.progress = progressPercentage.toFloat()

        val progressColorResId = when (goal.id) {
            "meditation" -> R.color.primary_orange
            "sleep" -> R.color.primary_purple
            "steps" -> R.color.primary_green
            "water" -> R.color.primary_blue
            "workout" -> R.color.primary_red
            else -> R.color.primary_green
        }
        circularProgressBar.progressBarColor = ContextCompat.getColor(this, progressColorResId)
        circularProgressBar.backgroundProgressBarColor = ContextCompat.getColor(this, R.color.light_gray_circle)

        val iconResId = when (goal.id) {
            "meditation" -> R.drawable.meditation_ic
            "sleep" -> R.drawable.sleep_ic
            "steps" -> R.drawable.step_ic
            "water" -> R.drawable.water_ic
            "workout" -> R.drawable.workout_ic
            else -> R.drawable.ic_happy_face
        }
        val iconTintResId = when (goal.id) {
            "meditation" -> R.color.primary_orange
            "sleep" -> R.color.primary_purple
            "steps" -> R.color.primary_green
            "water" -> R.color.primary_blue
            "workout" -> R.color.primary_red
            else -> R.color.primary_teal
        }
        ivWellnessIcon.setImageResource(iconResId)
        ivWellnessIcon.setColorFilter(ContextCompat.getColor(this, iconTintResId))

        tvWellnessValue.text = "${goal.currentProgress}/${goal.totalTarget} ${goal.unit}"
    }

    override fun onResume() {
        super.onResume()
        fetchUserData()
        fetchWellnessDataForCards()
    }
}