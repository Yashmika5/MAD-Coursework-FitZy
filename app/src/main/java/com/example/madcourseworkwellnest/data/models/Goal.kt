package com.example.madcourseworkwellnest.data.models

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes

data class Goal(
    val id: String = "",                  // Default empty string for id
    val title: String = "",               // Default empty string for title
    @DrawableRes val iconResId: Int = 0,   // Default 0 for icon
    @ColorRes val iconTintResId: Int = 0,  // Default 0 for icon tint
    var currentProgress: Int = 0,         // Default 0 for current progress
    var totalTarget: Int = 0,             // Default 0 for total target
    val unit: String = "",                // Default empty string for unit
    var isEnabled: Boolean = false,       // Default false for isEnabled
    var isExpanded: Boolean = false       // Default false for isExpanded
) {
    // This function converts the Goal object into a map format Firestore can use
    fun toMap(): Map<String, Any> {
        return mapOf(
            "id" to id,
            "title" to title,
            "currentProgress" to currentProgress,
            "totalTarget" to totalTarget,
            "unit" to unit,
            "isEnabled" to isEnabled
        )
    }
}
