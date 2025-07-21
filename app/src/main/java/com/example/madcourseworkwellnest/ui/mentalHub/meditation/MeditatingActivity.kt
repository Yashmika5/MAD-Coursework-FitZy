package com.example.madcourseworkwellnest.meditation

import android.content.Intent
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.airbnb.lottie.LottieAnimationView
import com.example.madcourseworkwellnest.R
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.slider.Slider
import com.google.firebase.auth.FirebaseAuth // Still good to have for general context, though not used for Firestore here
import java.util.Locale

class MeditatingActivity : AppCompatActivity() {

    private lateinit var backButton: ImageView
    private lateinit var volumeIcon: ImageView
    private lateinit var meditatingAnimation: LottieAnimationView
    private lateinit var meditatingDayText: TextView
    private lateinit var meditatingNewBeginningText: TextView
    private lateinit var replayButton: ImageButton
    private lateinit var playPauseFab: FloatingActionButton
    private lateinit var forwardButton: ImageButton
    private lateinit var meditationProgressSlider: Slider
    private lateinit var currentTimeText: TextView
    private lateinit var totalTimeText: TextView
    private lateinit var leaveButton: com.google.android.material.button.MaterialButton // Use MaterialButton

    private var mediaPlayer: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var isPlaying = false
    private var meditationDurationMillis: Int = 10 * 60 * 1000 // Default 10 minutes (in milliseconds)
    private var currentProgressMillis: Int = 0

    private val TAG = "MeditatingActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_meditating)

        // Initialize UI elements
        backButton = findViewById(R.id.back_button_meditating)
        volumeIcon = findViewById(R.id.volume_icon)
        meditatingAnimation = findViewById(R.id.meditating_animation)
        meditatingDayText = findViewById(R.id.meditating_day_text)
        meditatingNewBeginningText = findViewById(R.id.meditating_new_beginning_text)
        replayButton = findViewById(R.id.replay_button)
        playPauseFab = findViewById(R.id.play_pause_fab)
        forwardButton = findViewById(R.id.forward_button)
        meditationProgressSlider = findViewById(R.id.meditation_progress_slider)
        currentTimeText = findViewById(R.id.current_time_text)
        totalTimeText = findViewById(R.id.total_time_text)
        leaveButton = findViewById(R.id.leave_button)

        // Set listeners
        backButton.setOnClickListener {
            // Handle back press - maybe show a confirmation dialog
            onBackPressedDispatcher.onBackPressed()
        }

        volumeIcon.setOnClickListener {
            toggleVolume()
        }

        playPauseFab.setOnClickListener {
            togglePlayPause()
        }

        replayButton.setOnClickListener {
            seekBackward(10000) // Rewind 10 seconds
        }

        forwardButton.setOnClickListener {
            seekForward(10000) // Fast forward 10 seconds
        }

        leaveButton.setOnClickListener {
            // End the meditation session and navigate to completion screen
            completeMeditationSession(isFinishedNaturally = false)
        }

        // Initialize MediaPlayer
        mediaPlayer = MediaPlayer.create(this, R.raw.meditation_bg) // Make sure you have 'meditation_bg.mp3' in res/raw/
        mediaPlayer?.setOnCompletionListener {
            Log.d(TAG, "Meditation audio completed.")
            completeMeditationSession(isFinishedNaturally = true)
        }

        // Set total duration for slider and text
        meditationDurationMillis = mediaPlayer?.duration ?: (10 * 60 * 1000) // Fallback to 10 mins if audio not loaded
        totalTimeText.text = formatTime(meditationDurationMillis)
        meditationProgressSlider.valueTo = meditationDurationMillis.toFloat()

        meditationProgressSlider.addOnChangeListener { slider, value, fromUser ->
            if (fromUser) {
                mediaPlayer?.seekTo(value.toInt())
            }
        }

        // Start playback automatically (or you can add a separate play button)
        startPlayback()

        // --- NEW: Receive data from MeditationAreaActivity ---
        val meditationDayCount = intent.getIntExtra("MEDITATION_DAY_COUNT", 1) // Default to 1 if not passed
        // --- END NEW ---

        // Update UI dynamically using the received data
        meditatingDayText.text = "Day $meditationDayCount" // Now uses the actual day count
        meditatingNewBeginningText.text = "Focus on your breath." // Keep this as a static meditation prompt

        // Start updating progress
        updateProgressRunnable.run()
    }

    private fun startPlayback() {
        mediaPlayer?.start()
        isPlaying = true
        playPauseFab.setImageResource(R.drawable.ic_pause)
        Log.d(TAG, "Meditation started.")
    }

    private fun togglePlayPause() {
        if (isPlaying) {
            mediaPlayer?.pause()
            playPauseFab.setImageResource(R.drawable.ic_play_arrow)
            Log.d(TAG, "Meditation paused.")
        } else {
            mediaPlayer?.start()
            playPauseFab.setImageResource(R.drawable.ic_pause)
            Log.d(TAG, "Meditation resumed.")
        }
        isPlaying = !isPlaying
    }

    private fun toggleVolume() {
        // Implement volume control or mute/unmute
        // For simplicity, let's just show a toast
        Toast.makeText(this, "Volume control not yet implemented.", Toast.LENGTH_SHORT).show()
        Log.d(TAG, "Volume icon clicked.")
    }

    private fun seekBackward(milliseconds: Int) {
        mediaPlayer?.let {
            val newPosition = it.currentPosition - milliseconds
            it.seekTo(newPosition.coerceAtLeast(0))
            Log.d(TAG, "Seeked backward by ${milliseconds / 1000}s. New position: ${formatTime(it.currentPosition)}")
        }
    }

    private fun seekForward(milliseconds: Int) {
        mediaPlayer?.let {
            val newPosition = it.currentPosition + milliseconds
            it.seekTo(newPosition.coerceAtMost(meditationDurationMillis))
            Log.d(TAG, "Seeked forward by ${milliseconds / 1000}s. New position: ${formatTime(it.currentPosition)}")
        }
    }

    private val updateProgressRunnable = object : Runnable {
        override fun run() {
            mediaPlayer?.let {
                currentProgressMillis = it.currentPosition
                meditationProgressSlider.value = currentProgressMillis.toFloat()
                currentTimeText.text = formatTime(currentProgressMillis)
                // Schedule next update
                handler.postDelayed(this, 1000) // Update every second
            }
        }
    }

    private fun formatTime(millis: Int): String {
        val minutes = (millis / 1000) / 60
        val seconds = (millis / 1000) % 60
        return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    }

    private fun completeMeditationSession(isFinishedNaturally: Boolean) {
        mediaPlayer?.stop()
        mediaPlayer?.release()
        mediaPlayer = null
        handler.removeCallbacks(updateProgressRunnable)

        val intent = Intent(this, MeditatingCompleteActivity::class.java)
        // Pass duration for logging/display if needed
        val finalDurationMinutes = (currentProgressMillis / (1000 * 60)).coerceAtLeast(1) // At least 1 minute
        intent.putExtra("MEDITATION_DURATION_MINUTES", finalDurationMinutes)
        intent.putExtra("IS_COMPLETED_NATURALLY", isFinishedNaturally)
        startActivity(intent)
        finish() // Close this activity
        Log.d(TAG, "Meditation session ended. Duration: ${finalDurationMinutes} minutes. Naturally completed: $isFinishedNaturally")
    }

    override fun onDestroy() {
        super.onDestroy()
        mediaPlayer?.release()
        mediaPlayer = null
        handler.removeCallbacks(updateProgressRunnable)
        Log.d(TAG, "MeditatingActivity destroyed. Media player released.")
    }

    override fun onBackPressed() {
        // Handle back button press during meditation
        // It's good practice to ask for confirmation before leaving
        // For simplicity, let's just complete the session as 'not naturally finished'
        Toast.makeText(this, "Leaving meditation session.", Toast.LENGTH_SHORT).show()
        completeMeditationSession(isFinishedNaturally = false)
        super.onBackPressed()
    }
}