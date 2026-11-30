package com.bunc.tv.data

import androidx.compose.runtime.mutableStateListOf
import com.bunc.tv.data.model.Content
import com.bunc.tv.data.model.Section
import com.google.gson.Gson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Favorite channels, movies and series for the current profile.
 * Kept in memory as Compose state (so stars and the Favorites folder update instantly)
 * and saved to Prefs on every change.
 */
object Favorites {
    /** Folder id used for the Favorites entry in the side menu. */
    const val FOLDER_ID = "__favorites__"

    private data class Saved(
        val section: String = "",
        val id: Int = 0,
        val name: String = "",
        val logo: String? = null,
        val ext: String? = null,
        val seriesId: Int? = null
    )

    private val gson = Gson()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val items = mutableStateListOf<Content>()
    private var profile: String? = null

    private fun key(section: Section, id: Int) = "${section.name}:$id"

    /** Load the favorites of the active profile (cheap if already loaded). */
    suspend fun load() {
        val p = FolderOrder.profileKey()
        if (p == profile) return
        val json = ServiceLocator.prefs.getFavoritesJson(p)
        val list = try {
            gson.fromJson(json ?: "[]", Array<Saved>::class.java)?.toList().orEmpty()
        } catch (e: Exception) { emptyList() }
        items.clear()
        list.mapNotNull { s ->
            val sec = runCatching { Section.valueOf(s.section) }.getOrNull() ?: return@mapNotNull null
            Content(s.id, s.name, s.logo, sec, s.ext, s.seriesId)
        }.forEach { items.add(it) }
        profile = p
    }

    fun isFavorite(c: Content): Boolean = items.any { key(it.section, it.id) == key(c.section, c.id) }

    fun list(section: Section): List<Content> = items.filter { it.section == section }

    /** Adds or removes; returns true if it is now a favorite. */
    fun toggle(c: Content): Boolean {
        val i = items.indexOfFirst { key(it.section, it.id) == key(c.section, c.id) }
        val added = if (i >= 0) { items.removeAt(i); false } else { items.add(c); true }
        save()
        return added
    }

    private fun save() {
        val p = profile ?: return
        val json = gson.toJson(items.map { Saved(it.section.name, it.id, it.name, it.logo, it.containerExt, it.seriesId) })
        scope.launch { ServiceLocator.prefs.setFavoritesJson(p, json) }
    }
}
