package com.example.musiccamera.ui.pages



import android.content.Context

object PreferencesManager {
    private const val PREFS_NAME = "music_camera_prefs"
    private const val KEY_FIRST_TIME = "pref_first_time"

    /**
     * Returns true if this is the first time the app is opened (default = true).
     */
    fun isFirstTime(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_FIRST_TIME, true)
    }

    /**
     * Mark that the app has been opened at least once.
     */
    fun setNotFirstTime(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_FIRST_TIME, false).apply()
    }
}