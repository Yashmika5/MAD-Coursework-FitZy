package com.example.madcourseworkwellnest.ui.trackers

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.madcourseworkwellnest.R
import com.example.madcourseworkwellnest.ui.trackers.SleepTracker.SleepTrackerActivity
import com.example.madcourseworkwellnest.ui.trackers.steptracker.StepTrackerActivity // Keep if StepTrackerActivity is a separate activity
import com.example.madcourseworkwellnest.ui.trackers.waterTracker.WaterTrackerActivity
import com.google.android.material.card.MaterialCardView

class TrackersHomeFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate the layout for this fragment
        val view = inflater.inflate(R.layout.fragment_trackers_home, container, false)

        // Set the title for the activity's Action Bar (optional, as main activity manages it)
        // (activity as? AppCompatActivity)?.supportActionBar?.title = "Health Trackers"

        // --- Tracker Card Click Listeners ---
        val stepTrackerCard: MaterialCardView = view.findViewById(R.id.stepTrackerCard)
        val waterTrackerCard: MaterialCardView = view.findViewById(R.id.waterTrackerCard)
        val sleepTrackerCard: MaterialCardView = view.findViewById(R.id.sleepTrackerCard)

        stepTrackerCard.setOnClickListener {
            val intent = Intent(activity, StepTrackerActivity::class.java)
            startActivity(intent)
            activity?.overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left) // Optional: Add transition
        }

        waterTrackerCard.setOnClickListener {
            val intent = Intent(activity, WaterTrackerActivity::class.java)
            startActivity(intent)
            activity?.overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
        }

        sleepTrackerCard.setOnClickListener {
            val intent = Intent(activity, SleepTrackerActivity::class.java)
            startActivity(intent)
            activity?.overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
        }
        // --- End Tracker Card Click Listeners ---

        return view
    }
}