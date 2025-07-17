package com.example.madcourseworkwellnest.ui.mentalHub

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.madcourseworkwellnest.R
import com.example.madcourseworkwellnest.ui.trackers.steptracker.StepTrackerActivity // Keep if StepTrackerActivity is a separate activity for Mood Journal
import com.google.android.material.card.MaterialCardView

class MentalHubHomeFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate the layout for this fragment
        val view = inflater.inflate(R.layout.fragment_mentalhub_home, container, false)

        // Set the title for the activity's Action Bar (optional, handled by main activity)
        // (activity as? AppCompatActivity)?.supportActionBar?.title = "Mental Hub"

        // --- Tracker Card Click Listeners ---
        val moodJournalCard: MaterialCardView = view.findViewById(R.id.moodJournalCard)
        val medidateAreaCard: MaterialCardView = view.findViewById(R.id.MeditationAreaCard)

        moodJournalCard.setOnClickListener {
            // Currently set to StepTrackerActivity. Consider creating a MoodJournalActivity
            // or another fragment for Mood Journal details.
            val intent = Intent(activity, StepTrackerActivity::class.java)
            startActivity(intent)
            activity?.overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
        }

        medidateAreaCard.setOnClickListener {
            // Consider creating a MeditationActivity or another fragment for Meditation Area details.
            /* val intent = Intent(activity, MeditationActivity::class.java)
             startActivity(intent)
             activity?.overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left) */
        }
        // --- End Tracker Card Click Listeners ---

        return view
    }
}