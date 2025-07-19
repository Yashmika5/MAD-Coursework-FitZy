package com.example.madcourseworkwellnest.ui.home

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Button
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.example.madcourseworkwellnest.EditProfileActivity
import com.example.madcourseworkwellnest.R
import com.example.madcourseworkwellnest.data.models.Goal
import com.example.madcourseworkwellnest.data.models.User
import com.example.madcourseworkwellnest.HomeContainerActivity
import com.example.madcourseworkwellnest.ui.goals.MyGoalsFragment
import com.example.madcourseworkwellnest.ui.moodJournal.NewJournalActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.mikhaellopez.circularprogressbar.CircularProgressBar
import java.text.SimpleDateFormat
import java.util.*

import com.example.madcourseworkwellnest.data.models.JournalEntry
import com.google.firebase.Timestamp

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
        val view = inflater.inflate(R.layout.fragment_home, container, false)

        db = Firebase.firestore
        auth = FirebaseAuth.getInstance()

        tvDate = view.findViewById(R.id.tv_date)
        tvName = view.findViewById(R.id.tv_name)
        ivProfilePic = view.findViewById(R.id.iv_profile_pic)
        ivCalendar = view.findViewById(R.id.iv_calendar)
        ivNotification = view.findViewById(R.id.notificationCount)
        tvMood = view.findViewById(R.id.tvMood)
        moodIcon = view.findViewById(R.id.mood_icon)
        tvViewAll = view.findViewById(R.id.tv_view_all)

        wellnessStepsCard = view.findViewById(R.id.wellness_steps)
        wellnessWaterCard = view.findViewById(R.id.wellness_water)
        wellnessSleepCard = view.findViewById(R.id.wellness_sleep)

        fetchUserData()
        setupMoodIconListeners(view)

        tvViewAll.setOnClickListener {
            (activity as? HomeContainerActivity)?.let {
                it.loadFragment(MyGoalsFragment())
            }
        }

        btnNewEntry = view.findViewById(R.id.btn_new_entry)

        btnNewEntry.setOnClickListener {
            val intent = Intent(activity, NewJournalActivity::class.java)
            startActivity(intent)
        }

        ivProfilePic.setOnClickListener {
            val intent = Intent(activity, EditProfileActivity::class.java)
            startActivity(intent)
        }

        fetchWellnessDataForCards()

        return view
    }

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
            Glide.with(this)
                .load(user.profilePicUrl)
                .into(ivProfilePic)
        } else {
            ivProfilePic.setImageResource(R.drawable.defaultpfp)
        }

        ivNotification.text = user.notificationCount.toString()

        // --- MODIFIED LINE HERE ---
        // Convert the mood string (e.g., "HAPPY") to title case (e.g., "Happy") for display
        tvMood.text = user.currentMood.toLowerCase(Locale.getDefault())
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }

        // Mood icon logic still uses the uppercase string from Firestore, which is correct.
        when (user.currentMood) {
            "HAPPY" -> moodIcon.setImageResource(R.drawable.happyface_ic)
            "NEUTRAL" -> moodIcon.setImageResource(R.drawable.neutralface_ic)
            "SAD" -> moodIcon.setImageResource(R.drawable.sadface_ic)
            "ANGRY" -> moodIcon.setImageResource(R.drawable.angryface_ic)
            else -> moodIcon.setImageResource(R.drawable.neutralface_ic)
        }
    }

    private fun setupMoodIconListeners(view: View) {
        view.findViewById<ImageView>(R.id.iv_happy).setOnClickListener {
            updateMood("HAPPY") // Keep passing uppercase to match MoodType enum values and Firestore storage
        }
        view.findViewById<ImageView>(R.id.iv_neutral).setOnClickListener {
            updateMood("NEUTRAL") // Keep passing uppercase
        }
        view.findViewById<ImageView>(R.id.iv_sad).setOnClickListener {
            updateMood("SAD") // Keep passing uppercase
        }
        view.findViewById<ImageView>(R.id.iv_angry).setOnClickListener {
            updateMood("ANGRY") // Keep passing uppercase
        }
    }

    private fun updateMood(mood: String) {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            Log.e("HomeFragment", "User not logged in. Cannot update mood or journal.")
            return
        }

        db.collection("users").document(userId)
            .update("currentMood", mood)
            .addOnSuccessListener {
                Log.d("HomeFragment", "User's currentMood updated to: $mood")
                fetchUserData()
            }
            .addOnFailureListener { exception ->
                Log.e("HomeFragment", "Error updating user's currentMood: ${exception.message}", exception)
            }

        val todayDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val journalEntriesRef = db.collection("journal_entries")

        journalEntriesRef
            .whereEqualTo("userId", userId)
            .whereEqualTo("date", todayDate)
            .get()
            .addOnSuccessListener { querySnapshot ->
                if (!querySnapshot.isEmpty) {
                    val document = querySnapshot.documents[0]
                    journalEntriesRef.document(document.id)
                        .update("emotion", mood)
                        .addOnSuccessListener {
                            Log.d("HomeFragment", "Existing journal entry for $todayDate updated with mood: $mood (ID: ${document.id})")
                        }
                        .addOnFailureListener { e ->
                            Log.e("HomeFragment", "Error updating existing journal entry for $todayDate: ${e.message}", e)
                        }
                } else {
                    val newJournalEntry = JournalEntry(
                        userId = userId,
                        content = "",
                        date = todayDate,
                        title = "Daily Mood Check",
                        emotion = mood,
                        timestamp = Timestamp.now()
                    )
                    journalEntriesRef.add(newJournalEntry)
                        .addOnSuccessListener { documentReference ->
                            Log.d("HomeFragment", "New journal entry created for $todayDate with mood: $mood (ID: ${documentReference.id})")
                        }
                        .addOnFailureListener { e ->
                            Log.e("HomeFragment", "Error creating new journal entry for $todayDate: ${e.message}", e)
                        }
                }
            }
            .addOnFailureListener { e ->
                Log.e("HomeFragment", "Error querying journal entries for $todayDate: ${e.message}", e)
            }
    }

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
        fetchUserData()
        fetchWellnessDataForCards()
    }
}