package com.bunc.tv.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Small app-wide switches, read synchronously at startup and observable from Compose. */
object AppSettings {
    private lateinit var sp: SharedPreferences

    /** Play the highlighted channel in a small window on the Live TV screen. */
    var preview by mutableStateOf(true)
        private set

    /** Warn this many days before the subscription expires (0 = never warn). */
    var expiryWarnDays by mutableStateOf(7)
        private set

    fun init(context: Context) {
        sp = context.getSharedPreferences("bunc_settings", Context.MODE_PRIVATE)
        preview = sp.getBoolean("preview", true)
        expiryWarnDays = sp.getInt("expiry_warn_days", 7)
    }

    fun updateExpiryWarnDays(days: Int) {
        expiryWarnDays = days
        sp.edit().putInt("expiry_warn_days", days).apply()
    }

    /** True once per day per profile, so the expiry warning doesn't nag on every start. */
    fun shouldWarnToday(profile: String): Boolean {
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        val key = "expiry_warned_$profile"
        if (sp.getString(key, null) == today) return false
        sp.edit().putString(key, today).apply()
        return true
    }

    fun updatePreview(on: Boolean) {
        preview = on
        sp.edit().putBoolean("preview", on).apply()
    }
}
