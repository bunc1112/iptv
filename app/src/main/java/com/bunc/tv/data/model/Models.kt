package com.bunc.tv.data.model

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

/* ----------  Xtream Codes API response models  ---------- */

data class XtreamAuth(
    @SerializedName("user_info") val userInfo: UserInfo?,
    @SerializedName("server_info") val serverInfo: ServerInfo?
)

data class UserInfo(
    @SerializedName("auth") val auth: Int?,
    @SerializedName("status") val status: String?,
    @SerializedName("username") val username: String?,
    // Panels send these as numbers, strings or null, so read them loosely.
    @SerializedName("exp_date") val expDate: JsonElement? = null,
    @SerializedName("is_trial") val isTrial: JsonElement? = null,
    @SerializedName("max_connections") val maxConnections: JsonElement? = null,
    @SerializedName("active_cons") val activeCons: JsonElement? = null
)

/** Subscription details of an Xtream account. [expiresAt] is null when it never expires. */
data class Subscription(
    val status: String,
    val expiresAt: Long?,
    val maxConnections: Int?,
    val activeConnections: Int?,
    val trial: Boolean
) {
    /** Whole days left (0 = expires today), or null if it never expires. */
    fun daysLeft(now: Long = System.currentTimeMillis()): Long? =
        expiresAt?.let { (it - now).floorDiv(86_400_000L) }

    val expired: Boolean get() = expiresAt != null && expiresAt <= System.currentTimeMillis()
}

data class ServerInfo(
    @SerializedName("url") val url: String?,
    @SerializedName("port") val port: String?
)

data class XtCategory(
    @SerializedName("category_id") val categoryId: String?,
    @SerializedName("category_name") val categoryName: String?
)

data class XtLiveStream(
    @SerializedName("name") val name: String?,
    @SerializedName("stream_id") val streamId: Int?,
    @SerializedName("stream_icon") val streamIcon: String?,
    @SerializedName("category_id") val categoryId: String?
)

data class XtVodStream(
    @SerializedName("name") val name: String?,
    @SerializedName("stream_id") val streamId: Int?,
    @SerializedName("stream_icon") val streamIcon: String?,
    @SerializedName("category_id") val categoryId: String?,
    @SerializedName("container_extension") val containerExtension: String?
)

data class XtSeries(
    @SerializedName("name") val name: String?,
    @SerializedName("series_id") val seriesId: Int?,
    @SerializedName("cover") val cover: String?,
    @SerializedName("category_id") val categoryId: String?
)

/* get_series_info */
data class XtSeriesInfo(
    // Usually {"1":[...], "2":[...]}, but some panels send [[...],[...]] or [] — parsed by hand.
    @SerializedName("episodes") val episodes: JsonElement?
)

data class XtEpisode(
    @SerializedName("id") val id: String?,
    @SerializedName("title") val title: String?,
    @SerializedName("season") val season: Int?,
    @SerializedName("episode_num") val episodeNum: Int?,
    @SerializedName("container_extension") val containerExtension: String?
)

/* get_short_epg / get_simple_data_table — listings may be an array or an object */
data class XtEpgResponse(
    @SerializedName("epg_listings") val listings: JsonElement?
)

data class XtEpgItem(
    @SerializedName("title") val title: String?,          // base64 on most panels
    @SerializedName("description") val description: String?,
    @SerializedName("start") val start: String?,
    @SerializedName("end") val end: String?,
    @SerializedName("start_timestamp") val startTs: String?,
    @SerializedName("stop_timestamp") val stopTs: String?
)

/* ----------  UI-facing domain models  ---------- */

enum class Section { LIVE, MOVIES, SERIES }

data class Category(
    val id: String,
    val name: String
)

/** A browsable tile: a channel, a movie, or a series. */
data class Content(
    val id: Int,
    val name: String,
    val logo: String?,
    val section: Section,
    val containerExt: String? = null, // movies
    val seriesId: Int? = null         // series
)

data class Episode(
    val id: String,
    val title: String,
    val ext: String
)

/** One TV programme from the EPG. Times are epoch milliseconds. */
data class Program(
    val title: String,
    val description: String,
    val start: Long,
    val end: Long
) {
    fun isOn(now: Long) = now in start until end
    fun progress(now: Long): Float =
        if (end <= start) 0f else ((now - start).toFloat() / (end - start)).coerceIn(0f, 1f)
}
