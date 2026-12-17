package com.ascend.app.core

import android.content.Context

/**
 * User-controlled personal context stored only in the app's private preferences.
 * The profile is not embedded in source code; it is included in AI request context
 * only when a chat request is made.
 */
class UserProfileStore(context: Context) {
    private val preferences = context.getSharedPreferences("ascend_user_profile", Context.MODE_PRIVATE)

    fun profile(): String = preferences.getString(KEY_PROFILE, "").orEmpty()

    fun saveProfile(value: String) {
        preferences.edit().putString(KEY_PROFILE, value.trim().take(MAX_PROFILE_LENGTH)).apply()
    }

    fun clearProfile() {
        preferences.edit().remove(KEY_PROFILE).apply()
    }

    companion object {
        const val MAX_PROFILE_LENGTH = 5_000
        private const val KEY_PROFILE = "profile_text"
    }
}
