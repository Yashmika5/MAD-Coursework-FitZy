package com.example.madcourseworkwellnest

import android.graphics.Rect
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import android.util.Log

class MyGoalsActivity : AppCompatActivity() {

    private lateinit var goalsRecyclerView: RecyclerView
    private lateinit var goalsAdapter: GoalsAdapter
    private val goalsList = mutableListOf<Goal>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mygoals)

        Log.d("MyGoalsActivity", "onCreate: Activity created.")

        goalsRecyclerView = findViewById(R.id.goals_recycler_view)
        if (goalsRecyclerView == null) {
            Log.e("MyGoalsActivity", "onCreate: goalsRecyclerView is NULL! Check R.id.goals_recycler_view in activity_my_goals.xml")
            return
        } else {
            Log.d("MyGoalsActivity", "onCreate: RecyclerView found with ID: ${goalsRecyclerView.id}")
        }

        setupGoalsData()
        Log.d("MyGoalsActivity", "onCreate: Goals list size after setupGoalsData: ${goalsList.size}")
        if (goalsList.isEmpty()) {
            Log.w("MyGoalsActivity", "onCreate: Goals list is empty. RecyclerView will show nothing.")
        }

        setupRecyclerView()
        Log.d("MyGoalsActivity", "onCreate: setupRecyclerView method called.")

        if (goalsRecyclerView.adapter == null) {
            Log.e("MyGoalsActivity", "onCreate: AFTER setupRecyclerView, adapter is STILL NULL!")
        } else {
            Log.d("MyGoalsActivity", "onCreate: Adapter successfully attached. Item count: ${goalsRecyclerView.adapter?.itemCount}")
        }
    }

    private fun setupGoalsData() {
        goalsList.clear()

        // --- UPDATE THESE LINES TO INCLUDE THE UNIT STRING ---
        goalsList.add(Goal("steps", "Steps", R.drawable.step_ic, R.color.primary_green, 8342, 10000, "steps", true))
        goalsList.add(Goal("water", "Water Intake", R.drawable.water_ic, R.color.primary_blue, 1500, 2000, "ml", true)) // Changed to ml for water
        goalsList.add(Goal("sleep", "Sleep Hours", R.drawable.sleep_ic, R.color.primary_purple, 6, 8, "hrs", false))
        goalsList.add(Goal("workout", "Workout Sessions", R.drawable.workout_ic, R.color.primary_red, 3, 5, "sessions", true))
        goalsList.add(Goal("meditation", "Meditation Minutes", R.drawable.meditation_ic, R.color.primary_orange, 10, 15, "mins", false))
        // --- END UPDATE ---
    }

    private fun setupRecyclerView() {
        goalsAdapter = GoalsAdapter(goalsList)
        Log.d("MyGoalsActivity", "setupRecyclerView: GoalsAdapter initialized.")

        goalsRecyclerView.adapter = goalsAdapter
        Log.d("MyGoalsActivity", "setupRecyclerView: Adapter assigned to RecyclerView.")

        goalsRecyclerView.layoutManager = LinearLayoutManager(this)
        Log.d("MyGoalsActivity", "setupRecyclerView: LayoutManager set.")

        goalsRecyclerView.addItemDecoration(object : RecyclerView.ItemDecoration() {
            override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
                super.getItemOffsets(outRect, view, parent, state)
                if (parent.getChildAdapterPosition(view) != parent.adapter?.itemCount?.minus(1)) {
                    outRect.bottom = resources.getDimensionPixelSize(R.dimen.recycler_view_item_spacing)
                }
            }
        })
    }
}