package com.example.madcourseworkwellnest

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
        val unitTextView: TextView = itemView.findViewById(R.id.unit_text_view) // <--- ADD THIS LINE
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GoalViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.card_goal_item, parent, false)
        return GoalViewHolder(view)
    }

    override fun onBindViewHolder(holder: GoalViewHolder, position: Int) {
        val goal = goals[position]

        holder.goalTitle.text = goal.title
        holder.goalIcon.setImageResource(goal.iconResId)
        holder.goalIcon.setColorFilter(ContextCompat.getColor(holder.itemView.context, goal.iconTintResId))

        val progress = if (goal.totalTarget > 0) ((goal.currentProgress.toFloat() / goal.totalTarget) * 100).toInt() else 0
        holder.goalProgressBar.progress = progress

        // --- UPDATE THIS LINE TO INCLUDE THE UNIT IN PROGRESS TEXT ---
        holder.goalProgressText.text = "${goal.currentProgress}/${goal.totalTarget} ${goal.unit}"

        holder.toggleSwitch.isChecked = goal.isEnabled

        if (goal.isExpanded) {
            holder.expandedContentContainer.visibility = View.VISIBLE
            holder.editButton.visibility = View.GONE
            holder.toggleSwitch.visibility = View.GONE
            holder.targetEditText.setText(goal.totalTarget.toString())
            // --- UPDATE THIS LINE TO SET THE UNIT TEXT ---
            holder.unitTextView.text = goal.unit
            holder.targetEditText.hint = goal.totalTarget.toString() + " " + goal.unit // Update hint for clarity
        } else {
            holder.expandedContentContainer.visibility = View.GONE
            holder.editButton.visibility = View.VISIBLE
            holder.toggleSwitch.visibility = View.VISIBLE
        }

        holder.toggleSwitch.setOnCheckedChangeListener { _, isChecked ->
            goal.isEnabled = isChecked
            Toast.makeText(holder.itemView.context, "${goal.title} Goal ${if (isChecked) "Enabled" else "Disabled"}", Toast.LENGTH_SHORT).show()
        }

        holder.editButton.setOnClickListener {
            goal.isExpanded = !goal.isExpanded
            notifyItemChanged(position)
        }

        holder.cancelButton.setOnClickListener {
            goal.isExpanded = false
            notifyItemChanged(position)
        }

        holder.saveButton.setOnClickListener {
            val newTargetText = holder.targetEditText.text.toString()
            val newTarget = newTargetText.toIntOrNull()

            if (newTarget != null && newTarget > 0) {
                goal.totalTarget = newTarget
                goal.isExpanded = false
                notifyItemChanged(position)
                Toast.makeText(holder.itemView.context, "${goal.title} target saved to $newTarget ${goal.unit}", Toast.LENGTH_SHORT).show() // Add unit to toast
            } else {
                Toast.makeText(holder.itemView.context, "Please enter a valid target number", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun getItemCount() = goals.size
}