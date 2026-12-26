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

    fun init(context: Context) {
        sp = context.getSharedPreferences("bunc_settings", Context.MODE_PRIVATE)
        preview = sp.getBoolean("preview", true)
    }

    fun updatePreview(on: Boolean) {
        preview = on
        sp.edit().putBoolean("preview", on).apply()
    }
}
