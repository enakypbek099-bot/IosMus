package com.iosmus.app.ui

import android.util.LruCache
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

val Pink = Color(0xFFFF4D6D)
val Muted = Color(0xFFA1A1A6)

fun plr(n: Int): String {
    val a = n % 10
    val b = n % 100
    val w = if (a == 1 && b != 11) "трек" else if (a in 2..4 && (b < 10 || b >= 20)) "трека" else "треков"
    return "$n $w"
}

fun fmtTime(ms: Long): String {
    val s = (ms / 1000).toInt()
    return "%d:%02d".format(s / 60, s % 60)
}

private val GENRES = mapOf(
    "pop" to "Поп", "rock" to "Рок", "hip-hop" to "Хип-хоп", "hip hop" to "Хип-хоп",
    "rap" to "Рэп", "hip-hop/rap" to "Хип-хоп/Рэп", "r&b" to "R&B", "r&b/soul" to "R&B/Соул",
    "soul" to "Соул", "alternative" to "Альтернатива", "electronic" to "Электроника",
    "dance" to "Танцевальная", "classical" to "Классика", "jazz" to "Джаз",
    "country" to "Кантри", "metal" to "Метал", "latin" to "Латино", "reggaeton" to "Реггетон",
    "indie" to "Инди", "folk" to "Фолк", "soundtrack" to "Саундтрек", "k-pop" to "K-Pop",
)

fun ruGenre(g: String): String = GENRES[g.trim().lowercase()] ?: g

/** Мұқабасы жоқ карточкаға автор атынан шығатын градиент. */
fun coverBrush(key: String): Brush {
    val h = (abs(key.hashCode()) % 360).toFloat()
    return Brush.linearGradient(
        listOf(Color.hsv(h, .60f, .45f), Color.hsv((h + 50f) % 360f, .55f, .20f))
    )
}

private val coverCache = LruCache<String, ImageBitmap>(48)

/** Мұқаба файлын ең көбі [maxPx] өлшемде оқиды (кэшпен). */
@Composable
fun rememberCover(path: String?, maxPx: Int = 600): ImageBitmap? {
    val key = "$path@$maxPx"
    return produceState<ImageBitmap?>(
        initialValue = path?.let { coverCache.get(key) }, key1 = key
    ) {
        if (path == null) { value = null; return@produceState }
        coverCache.get(key)?.let { value = it; return@produceState }
        value = withContext(Dispatchers.IO) {
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, o)
            var s = 1
            while (o.outWidth / (s * 2) >= maxPx && o.outHeight / (s * 2) >= maxPx) s *= 2
            BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = s })
                ?.asImageBitmap()?.also { coverCache.put(key, it) }
        }
    }.value
}

/** Шыны тәрізді дөңгелек батырма. */
@Composable
fun GlassCircle(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = .10f))
            .border(1.dp, Color.White.copy(alpha = .22f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { content() }
}
