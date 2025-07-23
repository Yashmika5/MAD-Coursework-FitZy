package com.example.madcourseworkwellnest.ui.goals

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.madcourseworkwellnest.R
import com.example.madcourseworkwellnest.data.models.Goal
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MyGoalsFragment : Fragment() {

    private lateinit var goalsRecyclerView: RecyclerView
    private lateinit var goalsAdapter: GoalsAdapter // Assuming GoalsAdapter exists
    private val goalsList = mutableListOf<Goal>()
    private val TAG = "MyGoalsFragment" // Changed TAG for fragment

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate the layout for this fragment
        val view = inflater.inflate(R.layout.fragment_mygoals, container, false)

        goalsRecyclerView = view.findViewById(R.id.goals_recycler_view)

        setupRecyclerView()
        fetchGoalsData()

        return view
    }

    private fun fetchGoalsData() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid
        Log.d(TAG, "User ID: $userId")

        if (userId.isNullOrEmpty()) {
            Log.e(TAG, "fetchGoalsData: User is not logged in")
            Toast.makeText(context, "Error: User is not logged in", Toast.LENGTH_SHORT).show() // Use context
            return
        }

        Log.d(TAG, "fetchGoalsData: Fetching goals for user: $userId")
        val db = FirebaseFirestore.getInstance()

        db.collection("users")
            .document(userId)
            .collection("goals")
            .get()
            .addOnSuccessListener { result ->
                Log.d(TAG, "fetchGoalsData: Successfully retrieved goals from Firestore")
                Log.d(TAG, "Raw Firestore data: ${result.documents}")

                goalsList.clear()
                if (result.isEmpty) {
                    Log.d(TAG, "fetchGoalsData: No goals found for the user.")
                    Toast.makeText(context, "No goals found for this user.", Toast.LENGTH_SHORT).show() // Use context
                } else {
                    for (document in result) {
                        try {
                            val goal = document.toObject(Goal::class.java)
                            goalsList.add(goal)
                            Log.d(TAG, "Parsed Goal: ${goal.title}, Enabled: ${goal.isEnabled}")
                        } catch (e: Exception) {
                            Log.e(TAG, "Error parsing goal data for document ${document.id}: ${e.message}", e)
                        }
                    }
                    goalsAdapter.notifyDataSetChanged()
                    Log.d(TAG, "fetchGoalsData: RecyclerView notified of data change.")
                }
            }
            .addOnFailureListener { exception ->
                Log.e(TAG, "fetchGoalsData: Error getting documents: ${exception.message}", exception)
                Toast.makeText(context, "Error getting documents: ${exception.message}", Toast.LENGTH_LONG).show() // Use context
            }
    }

    private fun setupRecyclerView() {
        goalsAdapter = GoalsAdapter(goalsList)
        goalsRecyclerView.adapter = goalsAdapter
        goalsRecyclerView.layoutManager = LinearLayoutManager(context) // Use context
        Log.d(TAG, "setupRecyclerView: RecyclerView and Adapter initialized.")
    }

    override fun onResume() {
        super.onResume()
        Log.d(TAG, "onResume: Re-fetching goals data.")
        fetchGoalsData()
    }
}