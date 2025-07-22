package com.example.madcourseworkwellnest.ui.mentalHub

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.madcourseworkwellnest.R
import com.example.madcourseworkwellnest.meditation.MeditationAreaActivity
import com.example.madcourseworkwellnest.ui.moodJournal.MoodJournalHistoryActivity
import com.example.madcourseworkwellnest.ui.trackers.stepTracker.StepTrackerActivity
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
        val stepTrackerCard: MaterialCardView = view.findViewById(R.id.stepTrackerCard) // Assuming you have a card for step tracker in your layout

        moodJournalCard.setOnClickListener {
            val intent = Intent(activity, MoodJournalHistoryActivity::class.java)
            startActivity(intent)
            activity?.overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
        }

        medidateAreaCard.setOnClickListener {
            val intent = Intent(activity, MeditationAreaActivity::class.java)
            startActivity(intent)
            activity?.overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
        }

        stepTrackerCard.setOnClickListener {
            val intent = Intent(activity, StepTrackerActivity::class.java)
            startActivity(intent)
            activity?.overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
        }
        // --- End Tracker Card Click Listeners ---

        return view
    }
}