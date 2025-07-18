package com.example.madcourseworkwellnest.ui.moodJournal

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.madcourseworkwellnest.R
import com.example.madcourseworkwellnest.HomeContainerActivity
import com.example.madcourseworkwellnest.data.models.JournalEntry
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar
import android.util.Log // Keep Log for critical errors/debugging

class NewJournalActivity : AppCompatActivity() {

    private var selectedFrame: FrameLayout? = null
    private var selectedEmotion: String = ""
    private var existingJournalEntryId: String? = null

    private lateinit var journalTitleEditText: EditText
    private lateinit var journalEntryEditText: EditText
    private lateinit var createJournalButton: Button
    private lateinit var countChars: TextView

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val TAG = "NewJournalActivity" // Concise TAG for focused logging

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_moodjournal_new)

        // Only log activity start for debugging
        Log.d(TAG, "onCreate: Activity started. User UID: ${auth.currentUser?.uid ?: "N/A"}")

        supportActionBar?.hide()

        val backArrow: ImageView = findViewById(R.id.backButton)

        journalTitleEditText = findViewById(R.id.journalTitleEditText)
        journalEntryEditText = findViewById(R.id.journalEntryEditText)
        countChars = findViewById(R.id.countChars)
        createJournalButton = findViewById(R.id.createJournalButton)

        backArrow.setOnClickListener {
            navigateToHome()
        }

        journalEntryEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(charSequence: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(charSequence: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(editable: Editable?) {
                val charCount = editable?.length ?: 0
                countChars.text = "$charCount/300"

                if (charCount > 300) {
                    Toast.makeText(
                        applicationContext,
                        "Character limit exceeded. Please keep it under 300 characters.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        })

        val frameEmotionHappy: FrameLayout = findViewById(R.id.frameEmotionHappy)
        val frameEmotionNeutral: FrameLayout = findViewById(R.id.frameEmotionNeutral)
        val frameEmotionSad: FrameLayout = findViewById(R.id.frameEmotionSad)
        val frameEmotionAngry: FrameLayout = findViewById(R.id.frameEmotionAngry)

        frameEmotionHappy.setOnClickListener { onEmotionSelected(frameEmotionHappy, "Happy") }
        frameEmotionNeutral.setOnClickListener { onEmotionSelected(frameEmotionNeutral, "Neutral") }
        frameEmotionSad.setOnClickListener { onEmotionSelected(frameEmotionSad, "Sad") }
        frameEmotionAngry.setOnClickListener { onEmotionSelected(frameEmotionAngry, "Angry") }

        createJournalButton.setOnClickListener {
            handleJournalSubmission()
        }

        // Load today's entry when the activity starts
        loadTodayJournalEntry()
    }

    private fun navigateToHome() {
        val intent = Intent(this, HomeContainerActivity::class.java)
        // Clear activity stack to prevent going back to NewJournalActivity from Home
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right)
        finish()
    }

    fun onEmotionSelected(frame: FrameLayout, emotion: String) {
        selectedFrame?.background = null // Clear previous selection
        selectedFrame = frame
        selectedFrame?.setBackgroundResource(R.drawable.border_selected) // Apply new selection border
        selectedEmotion = emotion
        // Removed Toast message here for smoother UX
    }

    private fun handleJournalSubmission() {
        val userId = auth.currentUser?.uid

        if (userId.isNullOrEmpty()) {
            Toast.makeText(this, "User not logged in. Cannot save journal entry.", Toast.LENGTH_SHORT).show()
            Log.e(TAG, "handleJournalSubmission: User ID is null or empty. Aborting journal save.")
            return
        }

        if (existingJournalEntryId != null) {
            updateJournalEntry(userId)
        } else {
            createJournalEntry(userId)
        }
    }

    private fun createJournalEntry(userId: String) {
        val title = journalTitleEditText.text.toString().trim()
        val content = journalEntryEditText.text.toString().trim()

        if (!validateInputs(title, content)) {
            return // Validation failed, errors shown by validateInputs
        }

        val newJournalEntry = JournalEntry(
            userId = userId,
            title = title,
            content = content,
            emotion = selectedEmotion,
            timestamp = Timestamp.now()
        )

        db.collection("journal_entries")
            .add(newJournalEntry)
            .addOnSuccessListener { documentReference ->
                // Update the 'id' field within the newly created document
                db.collection("journal_entries").document(documentReference.id)
                    .update("id", documentReference.id)
                    .addOnSuccessListener {
                        updateUserMood(userId, selectedEmotion) // Update user's mood after successful journal save
                        Toast.makeText(this, "Journal entry created successfully!", Toast.LENGTH_SHORT).show()
                        navigateToHome()
                    }
                    .addOnFailureListener { e ->
                        // Log only, user facing toast is handled below
                        Log.e(TAG, "createJournalEntry: Error updating journal ID: ${e.message}", e)
                        Toast.makeText(this, "Error updating journal ID: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "createJournalEntry: Error creating journal entry: ${e.message}", e)
                Toast.makeText(this, "Error creating journal entry: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun updateJournalEntry(userId: String) {
        val title = journalTitleEditText.text.toString().trim()
        val content = journalEntryEditText.text.toString().trim()

        if (!validateInputs(title, content) || existingJournalEntryId == null) {
            return // Validation failed or no existing ID, errors shown by validateInputs
        }

        val updates = hashMapOf(
            "title" to title,
            "content" to content,
            "emotion" to selectedEmotion
            // Timestamp is not updated on purpose for existing entries to preserve original creation time
        )

        db.collection("journal_entries").document(existingJournalEntryId!!)
            .update(updates as Map<String, Any>)
            .addOnSuccessListener {
                updateUserMood(userId, selectedEmotion) // Update user's mood after successful journal update
                Toast.makeText(this, "Journal entry updated successfully!", Toast.LENGTH_SHORT).show()
                navigateToHome()
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "updateJournalEntry: Error updating journal entry: ${e.message}", e)
                Toast.makeText(this, "Error updating journal entry: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun validateInputs(title: String, content: String): Boolean {
        var isValid = true
        if (title.isEmpty()) {
            journalTitleEditText.error = "Journal title cannot be empty"
            isValid = false
        }
        if (content.isEmpty()) {
            journalEntryEditText.error = "Journal entry cannot be empty"
            isValid = false
        }
        if (selectedEmotion.isEmpty()) {
            Toast.makeText(this, "Please select an emotion", Toast.LENGTH_SHORT).show()
            isValid = false
        }
        return isValid
    }

    private fun loadTodayJournalEntry() {
        val userId = auth.currentUser?.uid

        if (userId.isNullOrEmpty()) {
            Toast.makeText(this, "User ID not available. Please log in.", Toast.LENGTH_SHORT).show()
            Log.e(TAG, "loadTodayJournalEntry: User ID is null or empty. Cannot load entries.")
            return
        }

        val calendar = Calendar.getInstance()
        calendar.timeZone = Calendar.getInstance().timeZone // Ensure correct timezone handling
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val startOfDay = Timestamp(calendar.time)

        calendar.add(Calendar.DAY_OF_MONTH, 1)
        val endOfDay = Timestamp(calendar.time)

        db.collection("journal_entries")
            .whereEqualTo("userId", userId)
            .whereGreaterThanOrEqualTo("timestamp", startOfDay)
            .whereLessThan("timestamp", endOfDay)
            .limit(1) // Limit to 1 as we only expect one entry per day per user
            .get()
            .addOnSuccessListener { querySnapshot ->
                if (!querySnapshot.isEmpty) {
                    val document = querySnapshot.documents[0]
                    val journalEntry = document.toObject(JournalEntry::class.java)

                    if (journalEntry != null) {
                        existingJournalEntryId = document.id
                        journalTitleEditText.setText(journalEntry.title)
                        journalEntryEditText.setText(journalEntry.content)
                        selectEmotionUI(journalEntry.emotion)
                        createJournalButton.text = "Update Journal"
                        Toast.makeText(this, "Loaded today's journal entry", Toast.LENGTH_SHORT).show()
                    } else {
                        Log.e(TAG, "loadTodayJournalEntry: Failed to parse document to JournalEntry object for ID: ${document.id}")
                    }
                } else {
                    createJournalButton.text = "Create Journal"
                    // No Toast needed if no entry is found, it's the normal state for new entry
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "loadTodayJournalEntry: Error loading journal entry: ${e.message}", e)
                Toast.makeText(this, "Error loading journal entry: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun selectEmotionUI(emotion: String) {
        // Find all emotion frames
        val frameEmotionHappy: FrameLayout = findViewById(R.id.frameEmotionHappy)
        val frameEmotionNeutral: FrameLayout = findViewById(R.id.frameEmotionNeutral)
        val frameEmotionSad: FrameLayout = findViewById(R.id.frameEmotionSad)
        val frameEmotionAngry: FrameLayout = findViewById(R.id.frameEmotionAngry)

        // Determine which frame corresponds to the loaded emotion
        val targetFrame = when (emotion) {
            "Happy" -> frameEmotionHappy
            "Neutral" -> frameEmotionNeutral
            "Sad" -> frameEmotionSad
            "Angry" -> frameEmotionAngry
            else -> null
        }

        // Apply selection to the target frame if found
        targetFrame?.let {
            onEmotionSelected(it, emotion)
        }
    }

    // --- Function to Update User's Current Mood ---
    private fun updateUserMood(userId: String, mood: String) {
        val userDocRef = db.collection("users").document(userId)
        val updates = hashMapOf("currentMood" to mood as Any) // Cast to Any for type safety with Map<String, Any>

        userDocRef.update(updates)
            .addOnSuccessListener {
                Log.d(TAG, "updateUserMood: User mood updated to: $mood for user $userId")
                // No user-facing Toast needed for this background operation
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "updateUserMood: Error updating user mood for $userId: ${e.message}", e)
                // Log the error, but avoid a Toast unless it severely impacts UX
            }
    }

    override fun onBackPressed() {
        super.onBackPressed()
        navigateToHome()
    }
}