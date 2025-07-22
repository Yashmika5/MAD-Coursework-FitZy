package com.example.madcourseworkwellnest.data

// Sealed class to represent different types of notifications
sealed class NotificationType {
    data class Header(val title: String) : NotificationType()
    data class Follow(
        val followerName: String,
        val time: String,
        val profileImageResId: Int // Resource ID for the profile image (e.g., R.drawable.my_image)
    ) : NotificationType()
    data class Like(
        val userName: String,
        val time: String,
        val profileImageResId: Int // Resource ID for the profile image
    ) : NotificationType()
}