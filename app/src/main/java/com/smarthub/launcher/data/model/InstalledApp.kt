package com.smarthub.launcher.data.model

import android.graphics.drawable.Drawable
import android.os.UserHandle

data class InstalledApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val icon: Drawable?,
    val userHandle: UserHandle? = null,
) {
    val componentKey: String
        get() = "$packageName/$activityName"
}
