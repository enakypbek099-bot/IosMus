package com.iosmus.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.abs

data class LyricLine(val timeMs: Long, val text: String)
data class Lyrics(val lines: List<LyricLine>, val synced: Boolean)

object LrcParser {
    private val TS = Regex("""\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]""")

    fun parse(raw: String): Lyrics {
        val timed = ArrayList<LyricLine>()
        val plain = ArrayList<String>()
        var anyStamp = false
        for (line in raw.replace("\r", "").split('\n')) {
            val stamps = TS.findAll(line).toList()
            if (stamps.isEmpty()) {
                val t = line.trim()
                // [ar:..] [ti:..] сияқты тегтерді өткізіп жібереміз
                if (t.startsWith("[") && t.endsWith("]") && t.contains(":")) continue
                plain += t
                continue
            }
            anyStamp = true
            val text = line.substring(stamps.last().range.last + 1).trim()
            for (m in stamps) {
                val min = m.groupValues[1].toLong()
                val sec = m.groupValues[2].toLong()
                val frac = m.groupValues[3]
                val ms = when (frac.length) {
                    0 -> 0L
                    1 -> frac.toLong() * 100
                    2 -> frac.toLong() * 10
                    else -> frac.take(3).toLong()
                }
                timed += LyricLine(min * 60_000 + sec * 1000 + ms, text)
            }
        }
        return if (anyStamp) Lyrics(timed.sortedBy { it.timeMs }, true)
        else Lyrics(plain.dropWhile { it.isEmpty() }.map { LyricLine(0L, it) }, false)
    }
}

/** Әндердің мәтіні: filesDir/lyrics/<id>.lrc. Интернеттен LRCLIB арқылы іздейді. */
class LyricsStore(ctx: Context) {

    private val dir = File(ctx.filesDir, "lyrics").apply { mkdirs() }
    private fun file(id: String) = File(dir, "$id.lrc")

    suspend fun load(id: String): String? = withContext(Dispatchers.IO) {
        try {
            val f = file(id)
            if (f.exists()) f.readText().ifBlank { null } else null
        } catch (_: Exception) { null }
    }

    suspend fun save(id: String, text: String) {
        withContext(Dispatchers.IO) {
            try { file(id).writeText(text) } catch (_: Exception) { }
        }
    }

    suspend fun delete(id: String) {
        withContext(Dispatchers.IO) {
            try { file(id).delete() } catch (_: Exception) { }
        }
    }

    /** LRCLIB: /api/search?track_name=..&artist_name=.. — табылмаса null. */
    suspend fun fetch(t: Track): String? = withContext(Dispatchers.IO) {
        try {
            val q = StringBuilder("https://lrclib.net/api/search?track_name=")
                .append(URLEncoder.encode(t.title, "UTF-8"))
            if (t.artist.isNotBlank() && t.artist != "Неизвестный") {
                q.append("&artist_name=").append(URLEncoder.encode(t.artist, "UTF-8"))
            }
            val c = URL(q.toString()).openConnection() as HttpURLConnection
            c.connectTimeout = 8000
            c.readTimeout = 8000
            c.setRequestProperty("User-Agent", "IosMus/1.0")
            try {
                if (c.responseCode != 200) return@withContext null
                val arr = JSONArray(c.inputStream.bufferedReader().use { it.readText() })
                pick(arr, t.durationMs / 1000.0)
            } finally {
                c.disconnect()
            }
        } catch (_: Exception) { null }
    }

    /** Ұзақтығы жақын (±8 с) және синхрондалған мәтінге басымдық береді. */
    private fun pick(arr: JSONArray, durSec: Double): String? {
        var best: String? = null
        var bestScore = Double.MAX_VALUE
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val synced = if (o.isNull("syncedLyrics")) "" else o.optString("syncedLyrics")
            val plain = if (o.isNull("plainLyrics")) "" else o.optString("plainLyrics")
            val text = synced.ifBlank { plain }
            if (text.isBlank()) continue
            val d = o.optDouble("duration", 0.0)
            val known = durSec > 0 && d > 0
            val diff = if (known) abs(d - durSec) else 0.0
            if (known && diff > 8.0) continue
            val score = diff + (if (synced.isBlank()) 100.0 else 0.0)
            if (score < bestScore) { bestScore = score; best = text }
        }
        return best
    }
}
