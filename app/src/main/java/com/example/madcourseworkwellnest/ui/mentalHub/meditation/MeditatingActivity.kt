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
    private var isMuted = false // NEW: State variable for mute/unmute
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
            showLeaveConfirmationBottomSheet()
        }

        volumeIcon.setOnClickListener {
            toggleVolume() // Now calls the updated function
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
            showLeaveConfirmationBottomSheet()
        }

        // Initialize MediaPlayer
        mediaPlayer = MediaPlayer.create(this, R.raw.meditation_bg) // Make sure you have 'meditation_bg.mp3' in res/raw/
        mediaPlayer?.setOnCompletionListener {
            Log.d(TAG, "Meditation audio completed.")
            completeMeditationSession(isFinishedNaturally = true)
        }

        // Set total duration for slider and text
        meditationDurationMillis = mediaPlayer?.duration ?: (10 * 60 * 1000)
        totalTimeText.text = formatTime(meditationDurationMillis)
        meditationProgressSlider.valueTo = meditationDurationMillis.toFloat()

        meditationProgressSlider.addOnChangeListener { slider, value, fromUser ->
            if (fromUser) {
                mediaPlayer?.seekTo(value.toInt())
            }
        }

        // Start playback automatically
        startPlayback()

        // Receive data from MeditationAreaActivity
        val meditationDayCount = intent.getIntExtra("MEDITATION_DAY_COUNT", 1)

        // Update UI dynamically using the received data
        meditatingDayText.text = "Day $meditationDayCount"
        meditatingNewBeginningText.text = "Focus on your breath."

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

    // NEW: Implemented toggleVolume function
    private fun toggleVolume() {
        mediaPlayer?.let { player ->
            if (isMuted) {
                // Unmute: set volume to full (1.0f)
                player.setVolume(1.0f, 1.0f)
                volumeIcon.setImageResource(R.drawable.ic_volume) // NEW ICON: Volume on
                //Toast.makeText(this, "Volume On", Toast.LENGTH_SHORT).show()
                //Log.d(TAG, "Volume unmuted.")
            } else {
                // Mute: set volume to zero (0.0f)
                player.setVolume(0.0f, 0.0f)
                volumeIcon.setImageResource(R.drawable.ic_volume_off) // NEW ICON: Volume off
                //Toast.makeText(this, "Volume Off", Toast.LENGTH_SHORT).show()
                //Log.d(TAG, "Volume muted.")
            }
            isMuted = !isMuted // Toggle the muted state
        } ?: run {
            Toast.makeText(this, "Audio not ready.", Toast.LENGTH_SHORT).show()
            Log.w(TAG, "Attempted to toggle volume, but media player is null.")
        }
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
        if (mediaPlayer != null) {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
            handler.removeCallbacks(updateProgressRunnable)
            Log.d(TAG, "Meditation media player released.")
        }

        val finalDurationMinutes = (currentProgressMillis / (1000 * 60)).coerceAtLeast(1)

        val meditationCompleteBottomSheet = MeditationCompleteBottomSheet.newInstance(
            durationMinutes = finalDurationMinutes,
            isCompletedNaturally = isFinishedNaturally,
            meditationDayCount = intent.getIntExtra("MEDITATION_DAY_COUNT", 1)
        )
        meditationCompleteBottomSheet.show(supportFragmentManager, "MeditationCompleteBottomSheet")

        Log.d(TAG, "Meditation session ended. Duration: ${finalDurationMinutes} minutes. Naturally completed: $isFinishedNaturally")
    }

    private fun showLeaveConfirmationBottomSheet() {
        val leaveBottomSheet = MeditationLeaveConfirmBottomSheet()
        leaveBottomSheet.show(supportFragmentManager, "MeditationLeaveConfirmBottomSheet")
    }

    override fun onDestroy() {
        super.onDestroy()
        mediaPlayer?.release()
        mediaPlayer = null
        handler.removeCallbacks(updateProgressRunnable)
        Log.d(TAG, "MeditatingActivity destroyed. Media player released.")
    }

    @SuppressLint("MissingSuperCall")
    override fun onBackPressed() {
        showLeaveConfirmationBottomSheet()
    }

    override fun onConfirmLeave() {
        completeMeditationSession(isFinishedNaturally = false)
    }

    override fun onCancelLeave() {
        Toast.makeText(this, "Resuming meditation...", Toast.LENGTH_SHORT).show()
        Log.d(TAG, "Meditation resumed after cancellation.")
        if (isPlaying) { // Only resume if it was playing before showing the dialog
            mediaPlayer?.start()
        }
    }
}