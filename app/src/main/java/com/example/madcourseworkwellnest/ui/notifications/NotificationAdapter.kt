package com.example.madcourseworkwellnest.ui.notifications

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.madcourseworkwellnest.R
import com.example.madcourseworkwellnest.data.NotificationType
import com.google.android.material.imageview.ShapeableImageView

class NotificationAdapter(private val notifications: List<NotificationType>) :
    RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val VIEW_TYPE_HEADER = 0
        private const val VIEW_TYPE_FOLLOW = 1
        private const val VIEW_TYPE_LIKE = 2
    }

    override fun getItemViewType(position: Int): Int {
        return when (notifications[position]) {
            is NotificationType.Header -> VIEW_TYPE_HEADER
            is NotificationType.Follow -> VIEW_TYPE_FOLLOW
            is NotificationType.Like -> VIEW_TYPE_LIKE
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return when (viewType) {
            VIEW_TYPE_HEADER -> {
                val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_notification_header, parent, false)
                HeaderViewHolder(view)
            }
            VIEW_TYPE_FOLLOW -> {
                val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_notification_follow, parent, false)
                FollowViewHolder(view)
            }
            VIEW_TYPE_LIKE -> {
                val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_notification_like, parent, false)
                LikeViewHolder(view)
            }
            else -> throw IllegalArgumentException("Invalid view type")
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = notifications[position]) {
            is NotificationType.Header -> (holder as HeaderViewHolder).bind(item)
            is NotificationType.Follow -> (holder as FollowViewHolder).bind(item)
            is NotificationType.Like -> (holder as LikeViewHolder).bind(item)
        }
    }

    override fun getItemCount(): Int = notifications.size

    class HeaderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val headerTextView: TextView = itemView.findViewById(R.id.headerTextView)
        fun bind(header: NotificationType.Header) {
            headerTextView.text = header.title
        }
    }

    class FollowViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val profileImage: ShapeableImageView = itemView.findViewById(R.id.profileImage)
        private val nameTextView: TextView = itemView.findViewById(R.id.nameTextView)
        private val actionTextView: TextView = itemView.findViewById(R.id.actionTextView)
        private val timeTextView: TextView = itemView.findViewById(R.id.timeTextView)

        fun bind(follow: NotificationType.Follow) {
            profileImage.setImageResource(follow.profileImageResId)
            nameTextView.text = follow.followerName
            actionTextView.text = "Started following you!"
            timeTextView.text = follow.time
        }
    }

    class LikeViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val profileImage: ShapeableImageView = itemView.findViewById(R.id.profileImage)
        private val nameTextView: TextView = itemView.findViewById(R.id.nameTextView)
        private val actionTextView: TextView = itemView.findViewById(R.id.actionTextView)
        private val timeTextView: TextView = itemView.findViewById(R.id.timeTextView)

        fun bind(like: NotificationType.Like) {
            profileImage.setImageResource(like.profileImageResId)
            nameTextView.text = like.userName
            actionTextView.text = "Liked Your Post"
            timeTextView.text = like.time
        }
    }
}