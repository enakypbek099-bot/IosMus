package com.iosmus.app.data

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/** "Избранное" беті үшін арнайы id. */
const val FAV_ID = "fav"

data class Playlist(
    val id: String,
    val name: String,
    val trackIds: List<String>,
)

/** Пайдаланушы плейлисттері. filesDir/playlists.json ішінде сақталады. */
class PlaylistStore(ctx: Context) {

    val playlists = mutableStateListOf<Playlist>()

    private val file = File(ctx.filesDir, "playlists.json")

    init { load() }

    /** Жаңа плейлист жасап, оның id-ін қайтарады. */
    fun create(name: String): String {
        val p = Playlist(
            UUID.randomUUID().toString(),
            name.trim().ifEmpty { "Новый плейлист" },
            emptyList()
        )
        playlists.add(p)
        save()
        return p.id
    }

    fun rename(id: String, name: String) {
        val n = name.trim()
        if (n.isNotEmpty()) update(id) { it.copy(name = n) }
    }

    fun delete(id: String) {
        playlists.removeAll { it.id == id }
        save()
    }

    fun setTracks(id: String, ids: List<String>) = update(id) { it.copy(trackIds = ids) }

    fun remove(id: String, trackId: String) =
        update(id) { it.copy(trackIds = it.trackIds - trackId) }

    private fun update(id: String, f: (Playlist) -> Playlist) {
        val i = playlists.indexOfFirst { it.id == id }
        if (i < 0) return
        playlists[i] = f(playlists[i])
        save()
    }

    private fun save() {
        try {
            val a = JSONArray()
            playlists.toList().forEach { p ->
                a.put(JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("tracks", JSONArray(p.trackIds))
                })
            }
            file.writeText(a.toString())
        } catch (_: Exception) { }
    }

    private fun load() {
        try {
            if (!file.exists()) return
            val a = JSONArray(file.readText())
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                val t = o.optJSONArray("tracks")
                val ids = ArrayList<String>()
                if (t != null) for (k in 0 until t.length()) ids += t.getString(k)
                playlists += Playlist(o.getString("id"), o.getString("name"), ids)
            }
        } catch (_: Exception) { }
    }
}
