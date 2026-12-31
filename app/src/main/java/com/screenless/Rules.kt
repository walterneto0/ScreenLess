package com.screenless

object Rules {
    const val YOUTUBE = "com.google.android.youtube"

    fun isBlocked(pkg: String, blocked: Set<String>, dialer: String?): Boolean =
        pkg != dialer && pkg in blocked

    fun isAdminScreen(className: String, showsAppName: Boolean, adminActive: Boolean): Boolean =
        adminActive && showsAppName && className.contains("DeviceAdmin")
}
