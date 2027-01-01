package com.hk.autostartapps

import android.graphics.drawable.Drawable

data class AppModel(
    val appName: String,
    val packageName: String,
    val icon: Drawable?,
    var isSelected: Boolean,
    val isSystemApp: Boolean,
    var customIntent: String = ""
)
