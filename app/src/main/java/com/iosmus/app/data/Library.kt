package com.iosmus.app.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.mutableStateListOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Телефоннан қосылған әндердің тізімі. Файлдардың өзі көшірілмейді:
 * тек URI (SAF рұқсатымен) және теглер/мұқаба сақталады.
 */
class Library(private val ctx: Context) {

    val tracks = mutableStateListOf<Track>()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val dbFile = File(ctx.filesDir, "library.json")
    private val coverDir = File(ctx.filesDir, "covers").apply { mkdirs() }

    init { load() }

    /** "Добавить музыку": таңдалған файлдарды оқып, тізімге қосады. */
    fun import(uris: List<Uri>) {
        scope.launch {
            val known = tracks.map { it.uri }.toHashSet()
            val added = ArrayList<Track>()
            for (u in uris) {
                if (u.toString() in known) continue
                try {
                    ctx.contentResolver.takePersistableUriPermission(
                        u, Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) { }
                added += readTrack(u)
            }
            if (added.isNotEmpty()) {
                withContext(Dispatchers.Main) {
                    tracks.addAll(added)
                    save(tracks.toList())
                }
            }
        }
    }

    /** ★ таңдаулыны қосады/өшіреді және бірден сақтайды. */
    fun toggleFav(id: String) {
        val i = tracks.indexOfFirst { it.id == id }
        if (i < 0) return
        tracks[i] = tracks[i].copy(fav = !tracks[i].fav)
        save(tracks.toList())
    }

    private fun readTrack(uri: Uri): Track {
        val id = UUID.nameUUIDFromBytes(uri.toString().toByteArray()).toString()
        val base = displayName(uri).substringBeforeLast('.')
        var title = ""
        var artist = ""
        var genre = ""
        var album = ""
        var dur = 0L
        var cover: String? = null

        val r = MediaMetadataRetriever()
        try {
            r.setDataSource(ctx, uri)
            fun m(k: Int) = r.extractMetadata(k)?.trim().orEmpty()
            title = m(MediaMetadataRetriever.METADATA_KEY_TITLE)
            artist = m(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                .ifEmpty { m(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST) }
            genre = m(MediaMetadataRetriever.METADATA_KEY_GENRE)
            album = m(MediaMetadataRetriever.METADATA_KEY_ALBUM)
            dur = m(MediaMetadataRetriever.METADATA_KEY_DURATION).toLongOrNull() ?: 0L
            r.embeddedPicture?.let { cover = saveCover(id, it) }
        } catch (_: Exception) {
        } finally {
            try { r.release() } catch (_: Exception) { }
        }

        // Тегі жоқ болса: "Автор - Ән" деген файл атынан аламыз
        if (title.isEmpty()) {
            val p = base.split(" - ", limit = 2)
            if (p.size == 2) {
                if (artist.isEmpty()) artist = p[0].trim()
                title = p[1].trim()
            } else title = base
        }
        if (artist.isEmpty()) artist = "Неизвестный"
        if (genre.isEmpty() || genre.matches(Regex("^\\(?\\d+\\)?$"))) genre = "Моя музыка"

        return Track(id, uri.toString(), title, artist, genre, album, dur, cover)
    }

    /** Мұқабаны ең көбі 1024 px етіп кішірейтіп, jpg ретінде сақтайды. */
    private fun saveCover(id: String, bytes: ByteArray): String? = try {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
        var s = 1
        while (o.outWidth / (s * 2) >= 1024 && o.outHeight / (s * 2) >= 1024) s *= 2
        val bmp = BitmapFactory.decodeByteArray(
            bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = s }
        )
        if (bmp == null) null else {
            val f = File(coverDir, "$id.jpg")
            f.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            bmp.recycle()
            f.absolutePath
        }
    } catch (_: Exception) { null }

    private fun displayName(uri: Uri): String = try {
        ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
            ?: uri.lastPathSegment.orEmpty()
    } catch (_: Exception) { uri.lastPathSegment.orEmpty() }

    private fun save(list: List<Track>) {
        scope.launch {
            try {
                val a = JSONArray()
                list.forEach {
                    a.put(JSONObject().apply {
                        put("id", it.id); put("uri", it.uri); put("title", it.title)
                        put("artist", it.artist); put("genre", it.genre); put("album", it.album)
                        put("dur", it.durationMs); put("cover", it.coverPath ?: "")
                        put("fav", it.fav)
                    })
                }
                dbFile.writeText(a.toString())
            } catch (_: Exception) { }
        }
    }

    private fun load() {
        try {
            if (!dbFile.exists()) return
            val a = JSONArray(dbFile.readText())
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                tracks += Track(
                    id = o.getString("id"), uri = o.getString("uri"),
                    title = o.getString("title"), artist = o.getString("artist"),
                    genre = o.getString("genre"), album = o.optString("album"),
                    durationMs = o.optLong("dur"),
                    coverPath = o.optString("cover").ifEmpty { null },
                    fav = o.optBoolean("fav", false),
                )
            }
        } catch (_: Exception) { }
    }
}
