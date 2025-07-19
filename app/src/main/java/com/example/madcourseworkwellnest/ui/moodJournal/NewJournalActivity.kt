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
import com.example.madcourseworkwellnest.data.models.MoodType // Make sure MoodType is imported
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale // Import Locale for .uppercase()
import android.util.Log

class NewJournalActivity : AppCompatActivity() {

    private var selectedFrame: FrameLayout? = null
    private var selectedEmotion: String = ""
    private var existingJournalEntryId: String? = null

    private lateinit var journalTitleEditText: EditText
    private lateinit var journalEntryEditText: EditText
    private lateinit var createJournalButton: Button
    private lateinit var countChars: TextView
    private lateinit var tvJournalDate: TextView

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val TAG = "NewJournalActivity"

    private lateinit var currentViewingDate: LocalDate // Date for the current journal view

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_moodjournal_new)

        Log.d(TAG, "onCreate: Activity started. User UID: ${auth.currentUser?.uid ?: "N/A"}")

        supportActionBar?.hide()

        val backArrow: ImageView = findViewById(R.id.backButton)

        journalTitleEditText = findViewById(R.id.journalTitleEditText)
        journalEntryEditText = findViewById(R.id.journalEntryEditText)
        countChars = findViewById(R.id.countChars)
        createJournalButton = findViewById(R.id.createJournalButton)
        tvJournalDate = findViewById(R.id.tvJournalDate) // Initialize the TextView for date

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

        frameEmotionHappy.setOnClickListener { onEmotionSelected(frameEmotionHappy, MoodType.HAPPY.name) }
        frameEmotionNeutral.setOnClickListener { onEmotionSelected(frameEmotionNeutral, MoodType.NEUTRAL.name) }
        frameEmotionSad.setOnClickListener { onEmotionSelected(frameEmotionSad, MoodType.SAD.name) }
        frameEmotionAngry.setOnClickListener { onEmotionSelected(frameEmotionAngry, MoodType.ANGRY.name) }

        createJournalButton.setOnClickListener {
            handleJournalSubmission()
        }

        // Determine the date to load/create for
        val dateString = intent.getStringExtra("SELECTED_DATE")
        if (dateString != null) {
            currentViewingDate = LocalDate.parse(dateString)
        } else {
            currentViewingDate = LocalDate.now() // Default to today if no date passed
        }

        // Display the determined date
        tvJournalDate.text = currentViewingDate.format(DateTimeFormatter.ofPattern("EEEE, MMMM dd, yyyy"))

        // Load the journal entry for the determined date
        loadJournalEntryForDate(currentViewingDate)
    }

    private fun navigateToHome() {
        val intent = Intent(this, HomeContainerActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right)
        finish()
    }

    fun onEmotionSelected(frame: FrameLayout, emotion: String) {
        selectedFrame?.background = null
        selectedFrame = frame
        selectedFrame?.setBackgroundResource(R.drawable.border_selected)
        selectedEmotion = emotion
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
            return
        }

        val newJournalEntry = JournalEntry(
            userId = userId,
            date = currentViewingDate.toString(), // Save the date string (YYYY-MM-DD)
            title = title,
            content = content,
            emotion = selectedEmotion,
            timestamp = Timestamp.now()
        )

        db.collection("journal_entries")
            .add(newJournalEntry)
            .addOnSuccessListener { documentReference ->
                db.collection("journal_entries").document(documentReference.id)
                    .update("id", documentReference.id)
                    .addOnSuccessListener {
                        // FIX FOR ISSUE 1: Conditionally update user's general mood
                        if (currentViewingDate == LocalDate.now()) {
                            updateUserMood(userId, selectedEmotion)
                        }
                        Toast.makeText(this, "Journal entry created successfully!", Toast.LENGTH_SHORT).show()
                        navigateToHome()
                    }
                    .addOnFailureListener { e ->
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
            return
        }

        val updates = hashMapOf(
            "title" to title,
            "content" to content,
            "emotion" to selectedEmotion,
            "date" to currentViewingDate.toString() // Ensure date is consistent on update
        )

        db.collection("journal_entries").document(existingJournalEntryId!!)
            .update(updates as Map<String, Any>)
            .addOnSuccessListener {
                // FIX FOR ISSUE 1: Conditionally update user's general mood
                if (currentViewingDate == LocalDate.now()) {
                    updateUserMood(userId, selectedEmotion)
                }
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
        if (selectedEmotion.isEmpty() || selectedEmotion == MoodType.NONE.name) {
            Toast.makeText(this, "Please select an emotion", Toast.LENGTH_SHORT).show()
            isValid = false
        }
        return isValid
    }

    private fun loadJournalEntryForDate(date: LocalDate) {
        val userId = auth.currentUser?.uid

        if (userId.isNullOrEmpty()) {
            Toast.makeText(this, "User ID not available. Please log in.", Toast.LENGTH_SHORT).show()
            Log.e(TAG, "loadJournalEntryForDate: User ID is null or empty. Cannot load entries.")
            return
        }

        db.collection("journal_entries")
            .whereEqualTo("userId", userId)
            .whereEqualTo("date", date.toString()) // Query using the "YYYY-MM-DD" string
            .limit(1)
            .get()
            .addOnSuccessListener { querySnapshot ->
                if (!querySnapshot.isEmpty) {
                    val document = querySnapshot.documents[0]
                    val journalEntry = document.toObject(JournalEntry::class.java)

                    if (journalEntry != null) {
                        existingJournalEntryId = document.id
                        journalTitleEditText.setText(journalEntry.title)
                        journalEntryEditText.setText(journalEntry.content)
                        selectEmotionUI(journalEntry.emotion) // Select emotion in UI
                        createJournalButton.text = "Update Journal"
                        Toast.makeText(this, "Loaded journal entry for ${date.format(DateTimeFormatter.ofPattern("MMM dd"))}", Toast.LENGTH_SHORT).show()
                    } else {
                        Log.e(TAG, "loadJournalEntryForDate: Failed to parse document to JournalEntry object for ID: ${document.id}")
                    }
                } else {
                    // No entry found for this date, reset UI for new entry
                    existingJournalEntryId = null
                    journalTitleEditText.text.clear()
                    journalEntryEditText.text.clear()
                    countChars.text = "0/300"
                    selectedFrame?.background = null // Clear emotion selection
                    selectedEmotion = MoodType.NONE.name // Reset selected emotion
                    createJournalButton.text = "Create Journal"
                    Toast.makeText(this, "No journal found for this date. Create new.", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "loadJournalEntryForDate: Error loading journal entry: ${e.message}", e)
                Toast.makeText(this, "Error loading journal entry: ${e.message}", Toast.LENGTH_LONG).show()
                // On error, assume new entry mode
                existingJournalEntryId = null
                journalTitleEditText.text.clear()
                journalEntryEditText.text.clear()
                countChars.text = "0/300"
                selectedFrame?.background = null
                selectedEmotion = MoodType.NONE.name
                createJournalButton.text = "Create Journal"
            }
    }

    private fun selectEmotionUI(emotion: String) {
        val frameEmotionHappy: FrameLayout = findViewById(R.id.frameEmotionHappy)
        val frameEmotionNeutral: FrameLayout = findViewById(R.id.frameEmotionNeutral)
        val frameEmotionSad: FrameLayout = findViewById(R.id.frameEmotionSad)
        val frameEmotionAngry: FrameLayout = findViewById(R.id.frameEmotionAngry)

        val targetFrame = when (emotion) {
            MoodType.HAPPY.name -> frameEmotionHappy
            MoodType.NEUTRAL.name -> frameEmotionNeutral
            MoodType.SAD.name -> frameEmotionSad
            MoodType.ANGRY.name -> frameEmotionAngry
            else -> null
        }

        targetFrame?.let {
            onEmotionSelected(it, emotion)
        } ?: run {
            selectedFrame?.background = null
            selectedFrame = null
            selectedEmotion = MoodType.NONE.name
        }
    }

    private fun updateUserMood(userId: String, mood: String) {
        val userDocRef = db.collection("users").document(userId)
        val updates = hashMapOf("currentMood" to mood as Any)

        userDocRef.update(updates)
            .addOnSuccessListener {
                Log.d(TAG, "updateUserMood: User mood updated to: $mood for user $userId")
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "updateUserMood: Error updating user mood for $userId: ${e.message}", e)
            }
    }

    override fun onBackPressed() {
        super.onBackPressed()
        navigateToHome()
    }
}