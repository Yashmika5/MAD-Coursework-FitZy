package com.example.madcourseworkwellnest

import androidx.annotation.DrawableRes
import androidx.annotation.ColorRes

data class Goal(
    val id: String,
    val title: String,
    @DrawableRes val iconResId: Int,
    @ColorRes val iconTintResId: Int,
    var currentProgress: Int,
    var totalTarget: Int,
    val unit: String, // <--- ADD THIS LINE
    var isEnabled: Boolean,
    var isExpanded: Boolean = false
)