package com.az.tube

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject

/**
 * Settings, subscriptions and (only when turned on) history, saved on the phone.
 * Every switch can be turned off in the Bạn tab (turning history off also deletes it).
 */
object Store {
    private lateinit var sp: SharedPreferences

    fun init(context: Context) {
        sp = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    }

    var audioOnly: Boolean
        get() = sp.getBoolean("audio_only", false)
        set(v) = sp.edit { putBoolean("audio_only", v) }

    /** Highest video height to download: 144..1080. */
    var maxQuality: Int
        get() = sp.getInt("max_quality", 720)
        set(v) = sp.edit { putInt("max_quality", v) }

    // ----- Switches, all on by default -----
    var watchHistoryOn: Boolean
        get() = sp.getBoolean("watch_history_on", true)
        set(v) = sp.edit { putBoolean("watch_history_on", v) }

    var searchHistoryOn: Boolean
        get() = sp.getBoolean("search_history_on", true)
        set(v) = sp.edit { putBoolean("search_history_on", v) }

    /** Home feed by topic (off: home shows only subscriptions). */
    var recommendationsOn: Boolean
        get() = sp.getBoolean("recommendations_on", true)
        set(v) = sp.edit { putBoolean("recommendations_on", v) }

    /** Keep playing videos from the same channel after the queue ends. */
    var autoplay: Boolean
        get() = sp.getBoolean("autoplay", true)
        set(v) = sp.edit { putBoolean("autoplay", v) }

    // ----- Updates -----
    /** Ask GitHub for a newer version when the app opens (at most every 12 hours). */
    var autoUpdateCheck: Boolean
        get() = sp.getBoolean("auto_update_check", true)
        set(v) = sp.edit { putBoolean("auto_update_check", v) }

    var lastUpdateCheck: Long
        get() = sp.getLong("last_update_check", 0L)
        set(v) = sp.edit { putLong("last_update_check", v) }

    /** A version the user chose "Để sau" for: not offered again automatically. */
    var skippedUpdate: String
        get() = sp.getString("skipped_update", "").orEmpty()
        set(v) = sp.edit { putString("skipped_update", v) }

    // ----- Data -----
    var searchHistory: List<String>
        get() = sp.getString("history", "").orEmpty().split('\n').filter { it.isNotBlank() }
        set(v) = sp.edit { putString("history", v.take(20).joinToString("\n")) }

    var subscriptions: List<ChannelItem>
        get() = readArray("subscriptions") { ChannelItem.fromJson(it) }
        set(v) = writeArray("subscriptions", v.map { it.toJson() })

    var blockedChannels: List<ChannelItem>
        get() = readArray("blocked_channels") { ChannelItem.fromJson(it) }
        set(v) = writeArray("blocked_channels", v.map { it.toJson() })

    var watchHistory: List<VideoItem>
        get() = readArray("watch_history") { VideoItem.fromJson(it) }
        set(v) = writeArray("watch_history", v.take(200).map { it.toJson() })

    // ----- Resume positions (only kept while watch history is on) -----
    private const val RESUME_KEY = "resume_positions"
    private const val RESUME_MAX = 300

    /** Where each video was left, in ms; 0 when there's nothing to resume. */
    fun resumePosition(url: String): Long = try {
        JSONObject(sp.getString(RESUME_KEY, "{}")!!).optLong(url, 0L)
    } catch (_: Exception) {
        0L
    }

    /** Saves where [url] was left. A position of 0 or less forgets it (watched to the end, or barely started). */
    fun saveResumePosition(url: String, positionMs: Long) {
        val obj = try { JSONObject(sp.getString(RESUME_KEY, "{}")!!) } catch (_: Exception) { JSONObject() }
        // Re-insert so the newest entry is last; the oldest are dropped when there are too many.
        obj.remove(url)
        if (positionMs > 0) obj.put(url, positionMs)
        while (obj.length() > RESUME_MAX) obj.remove(obj.keys().next())
        sp.edit { putString(RESUME_KEY, obj.toString()) }
    }

    fun clearResumePositions() = sp.edit { remove(RESUME_KEY) }

    private fun <T> readArray(key: String, parse: (org.json.JSONObject) -> T): List<T> = try {
        val arr = JSONArray(sp.getString(key, "[]"))
        List(arr.length()) { parse(arr.getJSONObject(it)) }
    } catch (_: Exception) {
        emptyList()
    }

    private fun writeArray(key: String, items: List<org.json.JSONObject>) {
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        sp.edit { putString(key, arr.toString()) }
    }
}
