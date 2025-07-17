package com.example.madcourseworkwellnest.data

sealed class NotificationType {
    data class Follow(val followerName: String, val time: String, val profileImageResId: Int) : NotificationType()
    data class Like(val userName: String, val time: String, val profileImageResId: Int) : NotificationType()
    data class Header(val title: String) : NotificationType()
}