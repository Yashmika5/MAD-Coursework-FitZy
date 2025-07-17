package com.example.madcourseworkwellnest.ui.goals

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.madcourseworkwellnest.data.models.Goal
import com.example.madcourseworkwellnest.R // Make sure this is imported correctly
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import android.util.Log

class GoalsAdapter(private val goals: MutableList<Goal>) :
    RecyclerView.Adapter<GoalsAdapter.GoalViewHolder>() {

    class GoalViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val iconBackground: View = itemView.findViewById(R.id.icon_background)
        val goalIcon: ImageView = itemView.findViewById(R.id.goal_icon)
        val goalTitle: TextView = itemView.findViewById(R.id.goal_title)
        val goalProgressBar: ProgressBar = itemView.findViewById(R.id.goal_progress_bar)
        val goalProgressText: TextView = itemView.findViewById(R.id.goal_progress_text)
        val toggleSwitch: SwitchCompat = itemView.findViewById(R.id.toggle_switch)
        val editButton: ImageView = itemView.findViewById(R.id.edit_button)
        val expandedContentContainer: LinearLayout = itemView.findViewById(R.id.expanded_content_container)
        val targetEditText: EditText = itemView.findViewById(R.id.target_edit_text)
        val cancelButton: Button = itemView.findViewById(R.id.cancel_button)
        val saveButton: Button = itemView.findViewById(R.id.save_button)
        val unitTextView: TextView = itemView.findViewById(R.id.unit_text_view)//;
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GoalViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.card_goal_item, parent, false)
        Log.d("GoalsAdapter", "onCreateViewHolder: View created for goal item.")
        return GoalViewHolder(view)
    }

    override fun onBindViewHolder(holder: GoalViewHolder, position: Int) {
        val goal = goals[position]
        // Enhanced logging to see the initial state of 'isEnabled'
        Log.d("GoalsAdapter", "onBindViewHolder: Binding goal - ${goal.title}, Target: ${goal.totalTarget}, Progress: ${goal.currentProgress}, Enabled: ${goal.isEnabled}")

        holder.goalTitle.text = goal.title

        // --- Icon and Tint Resource ID Mapping ---
        // These fields are not stored in Firestore, so we map them based on the goal's ID.
        // Make sure you have these drawable and color resources defined in your project!
        val iconResId = when (goal.id) {
            "meditation" -> R.drawable.meditation_ic // Replace with your actual drawable for meditation
            "sleep" -> R.drawable.sleep_ic           // Replace with your actual drawable for sleep
            "steps" -> R.drawable.step_ic            // Replace with your actual drawable for steps
            "water" -> R.drawable.water_ic           // Replace with your actual drawable for water
            "workout" -> R.drawable.workout_ic       // Replace with your actual drawable for workout
            else -> R.drawable.ic_happy_face         // Provide a default icon in case an ID isn't matched
        }
        val iconTintResId = when (goal.id) {
            "meditation" -> R.color.primary_orange   // Replace with your actual color for meditation icon
            "sleep" -> R.color.primary_purple
            "steps" -> R.color.primary_green
            "water" -> R.color.primary_blue
            "workout" -> R.color.primary_red
            else -> R.color.primary_teal             // Provide a default tint color
        }

        holder.goalIcon.setImageResource(iconResId)
        holder.goalIcon.setColorFilter(ContextCompat.getColor(holder.itemView.context, iconTintResId))
        // --- End Icon and Tint Fix ---

        val progress = if (goal.totalTarget > 0) ((goal.currentProgress.toFloat() / goal.totalTarget) * 100).toInt() else 0
        holder.goalProgressBar.progress = progress
        holder.goalProgressText.text = "${goal.currentProgress}/${goal.totalTarget} ${goal.unit}"

        // Set the initial state of the switch based on the goal's isEnabled property from Firestore
        holder.toggleSwitch.isChecked = goal.isEnabled

        // --- IMPORTANT: Toggle Switch Update Logic ---
        // Set the OnCheckedChangeListener AFTER setting the initial state to avoid spurious calls
        holder.toggleSwitch.setOnCheckedChangeListener { _, isChecked ->
            // Only proceed if the new checked state is different from the current goal state
            // This prevents an infinite loop if notifyItemChanged triggers onBindViewHolder again
            if (goal.isEnabled != isChecked) {
                goal.isEnabled = isChecked // Update the local Goal object
                Log.d("GoalsAdapter", "Switch changed for goal: ${goal.title}, New status: $isChecked. Updating Firestore.")
                // Pass the current position to updateGoalInFirestore so we can notify specific item change
                updateGoalInFirestore(holder, goal, position)
            }
        }
        // --- End Toggle Switch Update Logic ---

        if (goal.isExpanded) {
            Log.d("GoalsAdapter", "Goal expanded: ${goal.title}")
            holder.expandedContentContainer.visibility = View.VISIBLE
            holder.editButton.visibility = View.GONE
            holder.toggleSwitch.visibility = View.GONE
            holder.targetEditText.setText(goal.totalTarget.toString())
            holder.unitTextView.text = goal.unit
            // Set hint to include current target and unit for better UX
            holder.targetEditText.hint = "${goal.totalTarget} ${goal.unit}"
        } else {
            Log.d("GoalsAdapter", "Goal collapsed: ${goal.title}")
            holder.expandedContentContainer.visibility = View.GONE
            holder.editButton.visibility = View.VISIBLE
            holder.toggleSwitch.visibility = View.VISIBLE
        }

        holder.editButton.setOnClickListener {
            goal.isExpanded = !goal.isExpanded
            Log.d("GoalsAdapter", "Edit button clicked, expanding/collapsing goal: ${goal.title}")
            notifyItemChanged(position) // Re-bind the item to show/hide expanded content
        }

        holder.cancelButton.setOnClickListener {
            goal.isExpanded = false
            Log.d("GoalsAdapter", "Cancel button clicked, collapsing goal: ${goal.title}")
            notifyItemChanged(position) // Re-bind the item to hide expanded content
        }

        holder.saveButton.setOnClickListener {
            val newTargetText = holder.targetEditText.text.toString()
            val newTarget = newTargetText.toIntOrNull()

            if (newTarget != null && newTarget > 0) {
                goal.totalTarget = newTarget
                goal.isExpanded = false
                Log.d("GoalsAdapter", "Saving new target for goal: ${goal.title}, New target: $newTarget")
                notifyItemChanged(position) // Re-bind to reflect changes and collapse view

                // Save updated goal to Firestore
                updateGoalInFirestore(holder, goal, position) // Pass position for target update too
            } else {
                Log.e("GoalsAdapter", "Invalid target input for goal: ${goal.title}, entered: $newTargetText")
                Toast.makeText(holder.itemView.context, "Please enter a valid target number greater than 0", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Modified to accept 'position' to allow specific item updates
    private fun updateGoalInFirestore(holder: GoalViewHolder, goal: Goal, position: Int) {
        val userId = FirebaseAuth.getInstance().currentUser?.uid
        Log.d("GoalsAdapter", "Updating goal in Firestore for userId: $userId")

        if (userId == null) {
            Log.e("GoalsAdapter", "User not logged in to update goal.")
            Toast.makeText(holder.itemView.context, "Error: User not logged in to update goal.", Toast.LENGTH_SHORT).show()
            return
        }

        val db = FirebaseFirestore.getInstance()
        val goalRef = db.collection("users").document(userId).collection("goals").document(goal.id)

        // Use the toMap() method from your Goal data class to update Firestore
        goalRef.update(goal.toMap())
            .addOnSuccessListener {
                Log.d("GoalsAdapter", "Goal updated successfully in Firestore: ${goal.title}")
                Toast.makeText(holder.itemView.context, "Goal updated: ${goal.title}", Toast.LENGTH_SHORT).show()
                // IMPORTANT: Notify the adapter to re-bind ONLY the affected item.
                // This ensures the UI for the specific goal is updated immediately after Firestore confirms the write.
                notifyItemChanged(position)
            }
            .addOnFailureListener { e ->
                Log.e("GoalsAdapter", "Failed to update goal in Firestore: ${e.message}")
                Toast.makeText(holder.itemView.context, "Failed to update data: ${e.message}", Toast.LENGTH_LONG).show()
                // Optional: If the update fails, you might want to revert the local UI state
                // by setting holder.toggleSwitch.isChecked = !goal.isEnabled (if it was a toggle)
                // or by re-fetching all goals in MyGoalsActivity. For now, we just show a toast.
            }
    }

    override fun getItemCount() = goals.size
}