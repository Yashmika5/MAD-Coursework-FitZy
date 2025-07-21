package com.example.madcourseworkwellnest.meditation

import android.annotation.SuppressLint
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
import com.google.android.material.button.MaterialButton
import java.util.Locale

// MeditatingActivity now implements the listener interface
class MeditatingActivity : AppCompatActivity(), MeditationLeaveConfirmBottomSheet.LeaveConfirmationListener {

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
    private lateinit var leaveButton: MaterialButton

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
            // Show confirmation bottom sheet instead of directly exiting
            showLeaveConfirmationBottomSheet()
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
            // Show confirmation bottom sheet instead of directly exiting
            showLeaveConfirmationBottomSheet()
        }

        // Initialize MediaPlayer
        mediaPlayer = MediaPlayer.create(this, R.raw.meditation_bg) // Make sure you have 'meditation_bg.mp3' in res/raw/
        mediaPlayer?.setOnCompletionListener {
            Log.d(TAG, "Meditation audio completed.")
            completeMeditationSession(isFinishedNaturally = true) // This still completes naturally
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

        // Receive data from MeditationAreaActivity
        val meditationDayCount = intent.getIntExtra("MEDITATION_DAY_COUNT", 1) // Default to 1 if not passed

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

    // This function is now called when the user confirms leaving
    private fun completeMeditationSession(isFinishedNaturally: Boolean) {
        // Ensure media player is stopped and released only once
        if (mediaPlayer != null) {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
            handler.removeCallbacks(updateProgressRunnable)
            Log.d(TAG, "Meditation media player released.")
        }


        val finalDurationMinutes = (currentProgressMillis / (1000 * 60)).coerceAtLeast(1) // At least 1 minute

        val meditationCompleteBottomSheet = MeditationCompleteBottomSheet.newInstance(
            durationMinutes = finalDurationMinutes,
            isCompletedNaturally = isFinishedNaturally,
            meditationDayCount = intent.getIntExtra("MEDITATION_DAY_COUNT", 1) // Pass the day count received
        )
        meditationCompleteBottomSheet.show(supportFragmentManager, "MeditationCompleteBottomSheet")

        // No finish() here, MeditatingActivity stays active behind the bottom sheet
        Log.d(TAG, "Meditation session ended. Duration: ${finalDurationMinutes} minutes. Naturally completed: $isFinishedNaturally")
    }

    // Function to show the confirmation bottom sheet
    private fun showLeaveConfirmationBottomSheet() {
        val leaveBottomSheet = MeditationLeaveConfirmBottomSheet()
        leaveBottomSheet.show(supportFragmentManager, "MeditationLeaveConfirmBottomSheet")
    }

    override fun onDestroy() {
        super.onDestroy()
        // Ensure media player is fully released on activity destruction
        mediaPlayer?.release()
        mediaPlayer = null
        handler.removeCallbacks(updateProgressRunnable)
        Log.d(TAG, "MeditatingActivity destroyed. Media player released.")
    }

    @SuppressLint("MissingSuperCall")
    override fun onBackPressed() {
        // When back button is pressed, show the leave confirmation
        showLeaveConfirmationBottomSheet()
        // Do NOT call super.onBackPressed() here, as we are handling the back press ourselves.
    }

    // --- Implementation of LeaveConfirmationListener ---
    override fun onConfirmLeave() {
        // User confirmed leaving, now proceed to the completion screen (not naturally finished)
        completeMeditationSession(isFinishedNaturally = false)
    }

    override fun onCancelLeave() {
        // User cancelled leaving, do nothing (bottom sheet is already dismissed)
        Toast.makeText(this, "Resuming meditation...", Toast.LENGTH_SHORT).show()
        Log.d(TAG, "Meditation resumed after cancellation.")
        // You might want to ensure playback resumes if it was paused before showing the dialog
        if (!isPlaying) {
            togglePlayPause() // Resume playback if it was paused
        }
    }
}