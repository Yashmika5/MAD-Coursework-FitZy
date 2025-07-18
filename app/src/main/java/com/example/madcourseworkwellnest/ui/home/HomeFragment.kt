package com.example.madcourseworkwellnest.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Button
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.example.madcourseworkwellnest.R
import com.example.madcourseworkwellnest.data.models.Goal
import com.example.madcourseworkwellnest.data.models.User
import com.example.madcourseworkwellnest.HomeContainerActivity // Import HomeContainerActivity
import com.example.madcourseworkwellnest.ui.goals.MyGoalsFragment // Import MyGoalsFragment
import com.example.madcourseworkwellnest.ui.moodJournal.NewJournalActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.mikhaellopez.circularprogressbar.CircularProgressBar
import java.text.SimpleDateFormat
import java.util.*

class HomeFragment : Fragment() {

    // UI elements for the header and mood tracker
    private lateinit var tvDate: TextView
    private lateinit var tvName: TextView
    private lateinit var ivProfilePic: ImageView
    private lateinit var ivCalendar: ImageView
    private lateinit var ivNotification: TextView
    private lateinit var tvMood: TextView
    private lateinit var moodIcon: ImageView
    private lateinit var tvViewAll: TextView
    private lateinit var btnNewEntry: Button


    // UI elements for the wellness cards (Step, Water, Sleep)
    private lateinit var wellnessStepsCard: View
    private lateinit var wellnessWaterCard: View
    private lateinit var wellnessSleepCard: View

    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate the layout for this fragment
        val view = inflater.inflate(R.layout.fragment_home, container, false)

        // Initialize Firebase
        db = Firebase.firestore
        auth = FirebaseAuth.getInstance()

        // Initialize views from the inflated layout
        tvDate = view.findViewById(R.id.tv_date)
        tvName = view.findViewById(R.id.tv_name)
        ivProfilePic = view.findViewById(R.id.iv_profile_pic)
        ivCalendar = view.findViewById(R.id.iv_calendar)
        ivNotification = view.findViewById(R.id.notificationCount)
        tvMood = view.findViewById(R.id.tvMood)
        moodIcon = view.findViewById(R.id.mood_icon)
        tvViewAll = view.findViewById(R.id.tv_view_all)

        // Initialize references to the included wellness card layouts
        wellnessStepsCard = view.findViewById(R.id.wellness_steps)
        wellnessWaterCard = view.findViewById(R.id.wellness_water)
        wellnessSleepCard = view.findViewById(R.id.wellness_sleep)

        // Fetch user data (for header and mood)
        fetchUserData()

        // Set up click listeners for mood icons
        setupMoodIconListeners(view)

        // Set up the "View All" click listener
        tvViewAll.setOnClickListener {
            // Navigate to MyGoalsFragment within the HomeContainerActivity
            (activity as? HomeContainerActivity)?.let {
                it.loadFragment(MyGoalsFragment())
                // Optionally, update the selected item in the BottomNavigationView
                // if the HomeContainerActivity exposes a method for it.
                // For example: it.bottomNavigationView.selectedItemId = R.id.navigation_target
            }
        }

        btnNewEntry = view.findViewById(R.id.btn_new_entry)

        btnNewEntry.setOnClickListener {
            val intent = Intent(activity, NewJournalActivity::class.java)
            startActivity(intent)
        }

        // Fetch and display wellness data for the cards
        fetchWellnessDataForCards()

        return view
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
                android.util.Log.e("HomeFragment", "Error fetching user data: ${exception.message}")
            }
    }

    private fun updateHeaderAndMoodUI(user: User) {
        val currentDate = SimpleDateFormat("EEE. dd MMM yyyy", Locale.getDefault()).format(Date())
        tvDate.text = currentDate
        tvName.text = "Hi, ${user.name}"

        if (user.profilePicUrl.isNotEmpty()) {
            Glide.with(this) // Use 'this' (Fragment) for context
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

    private fun setupMoodIconListeners(view: View) {
        view.findViewById<ImageView>(R.id.iv_happy).setOnClickListener {
            updateMood("Happy")
        }
        view.findViewById<ImageView>(R.id.iv_neutral).setOnClickListener {
            updateMood("Neutral")
        }
        view.findViewById<ImageView>(R.id.iv_sad).setOnClickListener {
            updateMood("Sad")
        }
        view.findViewById<ImageView>(R.id.iv_angry).setOnClickListener {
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
                fetchUserData() // Refresh UI after mood update
            }
            .addOnFailureListener { exception ->
                android.util.Log.e("HomeFragment", "Error updating mood: ${exception.message}")
            }
    }

    // --- Functions for Wellness Cards ---

    private fun fetchWellnessDataForCards() {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            android.util.Log.e("HomeFragment", "User not logged in to fetch wellness data for cards. Cannot proceed.")
            wellnessStepsCard.visibility = View.GONE
            wellnessWaterCard.visibility = View.GONE
            wellnessSleepCard.visibility = View.GONE
            return
        }

        android.util.Log.d("HomeFragment", "Fetching wellness data for cards for user: $userId")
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
                        android.util.Log.d("HomeFragment", "Successfully fetched and parsed $goalId data: $goal")
                        updateWellnessCardUI(cardView, goal)
                        cardView.visibility = View.VISIBLE
                    } else {
                        android.util.Log.d("HomeFragment", "Wellness item '$goalId' not found or is not enabled for user $userId. Hiding card.")
                        cardView.visibility = View.GONE
                    }
                } else {
                    android.util.Log.d("HomeFragment", "Document for wellness item '$goalId' does not exist in Firestore for user $userId. Hiding card.")
                    cardView.visibility = View.GONE
                }
            }
            .addOnFailureListener { e ->
                android.util.Log.e("HomeFragment", "Error fetching wellness data for '$goalId': ${e.message}", e)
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

        // Use requireContext() or activity for context in fragments
        val progressColorResId = when (goal.id) {
            "meditation" -> R.color.primary_orange
            "sleep" -> R.color.primary_purple
            "steps" -> R.color.primary_green
            "water" -> R.color.primary_blue
            "workout" -> R.color.primary_red
            else -> R.color.primary_green
        }
        circularProgressBar.progressBarColor = ContextCompat.getColor(requireContext(), progressColorResId)
        circularProgressBar.backgroundProgressBarColor = ContextCompat.getColor(requireContext(), R.color.light_gray_circle)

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
        ivWellnessIcon.setColorFilter(ContextCompat.getColor(requireContext(), iconTintResId))

        tvWellnessValue.text = "${goal.currentProgress}/${goal.totalTarget} ${goal.unit}"
    }

    override fun onResume() {
        super.onResume()
        // It's safe to call these in onResume as they fetch data and update UI
        fetchUserData()
        fetchWellnessDataForCards()
    }
}
