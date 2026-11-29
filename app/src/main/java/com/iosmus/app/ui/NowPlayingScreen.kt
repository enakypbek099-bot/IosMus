package com.iosmus.app.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Speaker
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iosmus.app.data.PlaylistStore
import com.iosmus.app.data.Track
import com.iosmus.app.player.PlayerController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Now Playing: толық экранды үлкен плеер.
 * Мұқаба + прогресс + дыбыс + ★ + "···" + Lossless белгісі + төменгі 3 белгі.
 */
@Composable
fun NowPlayingScreen(
    track: Track,
    isPlaying: Boolean,
    player: PlayerController,
    store: PlaylistStore,
    onToggleFav: (String) -> Unit,
    onClose: () -> Unit,
) {
    val ctx = LocalContext.current
    val tint = rememberTint(track)
    val cover = rememberCover(track.coverPath, 1024)
    val quality = produceState("", track.id) {
        value = audioQuality(ctx.applicationContext, track.uri)
    }.value

    var menu by remember { mutableStateOf(false) }
    var showPl by remember { mutableStateOf(false) }
    var showNew by remember { mutableStateOf(false) }

    // Прогресс
    var pos by remember { mutableLongStateOf(0L) }
    var dur by remember { mutableLongStateOf(track.durationMs) }
    var seeking by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(track.id) {
        while (true) {
            pos = player.positionMs()
            val d = player.durationMs()
            dur = if (d > 0) d else track.durationMs
            delay(250)
        }
    }
    val frac = seeking ?: if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f
    val shownPos = seeking?.let { (it * dur).toLong() } ?: pos

    // Дыбыс (телефонның жүйелік дыбысы)
    val am = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVol = remember { am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var vol by remember { mutableFloatStateOf(am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol) }
    var volDrag by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            if (!volDrag) vol = am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol
            delay(400)
        }
    }

    var drag by remember { mutableFloatStateOf(0f) }

    Box(
        Modifier
            .fillMaxSize()
            .background(tint)
            .pointerInput(Unit) { detectTapGestures { } } // астындағы бетке басылмасын
    ) {
        // ---------- Мұқаба (экран жиегіне дейін, төменге қарай өшеді) ----------
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        Brush.verticalGradient(
                            0f to Color.Black,
                            0.88f to Color.Black,
                            0.95f to Color.Black.copy(alpha = .5f),
                            1f to Color.Transparent
                        ),
                        blendMode = BlendMode.DstIn
                    )
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { drag = 0f },
                        onDragEnd = { if (drag > 150f) onClose() },
                        onDragCancel = { drag = 0f },
                        onVerticalDrag = { change, dy -> change.consume(); drag += dy }
                    )
                }
                .background(coverBrush(track.artist)),
            contentAlignment = Alignment.Center
        ) {
            if (cover != null) {
                Image(cover, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                Text(
                    track.artist.take(1).uppercase().ifEmpty { "♪" },
                    color = Color.White.copy(alpha = .85f), fontSize = 140.sp, fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // ---------- Төменгі блок ----------
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 20.dp, end = 20.dp, bottom = 18.dp)
        ) {
            // Атауы, авторы, ★ және "···"
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        track.title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold,
                        maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        track.artist, color = Color.White.copy(alpha = .62f), fontSize = 18.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp)
                    )
                }
                Box(
                    Modifier.size(44.dp).clip(CircleShape).clickable { onToggleFav(track.id) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (track.fav) Icons.Filled.Star else Icons.Filled.StarBorder,
                        if (track.fav) "Убрать из избранного" else "В избранное",
                        Modifier.size(28.dp), tint = Color.White
                    )
                }
                Box {
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).clickable { menu = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.MoreHoriz, "Меню", Modifier.size(28.dp), tint = Color.White)
                    }
                    DropdownMenu(
                        expanded = menu,
                        onDismissRequest = { menu = false },
                        modifier = Modifier.background(Color(0xFF2C2C30))
                    ) {
                        DropdownMenuItem(
                            text = { Text("Добавить в плейлист", color = Color.White) },
                            onClick = { menu = false; showPl = true }
                        )
                    }
                }
            }

            // Прогресс сызығы
            Bar(
                fraction = frac, height = 30.dp,
                onChange = { seeking = it },
                onDone = { f ->
                    val target = (f * dur).toLong()
                    player.seekTo(target)
                    pos = target
                    seeking = null
                },
                modifier = Modifier.padding(top = 18.dp)
            )

            // Уақыт | белгі | қалған уақыт
            Box(Modifier.fillMaxWidth()) {
                Text(
                    fmtTime(shownPos), color = Color.White.copy(alpha = .6f), fontSize = 12.sp,
                    modifier = Modifier.align(Alignment.CenterStart)
                )
                Box(Modifier.align(Alignment.Center)) { QualityBadge(quality) }
                Text(
                    "-" + fmtTime((dur - shownPos).coerceAtLeast(0L)),
                    color = Color.White.copy(alpha = .6f), fontSize = 12.sp,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }

            // ⏪ ⏯ ⏩
            Row(
                Modifier.fillMaxWidth().padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(48.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CtlBtn(Icons.Filled.FastRewind, "Назад", 38.dp) { player.previous() }
                CtlBtn(
                    if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    "Играть", 54.dp
                ) { player.toggle() }
                CtlBtn(Icons.Filled.FastForward, "Далее", 38.dp) { player.next() }
            }

            // Дыбыс
            Row(
                Modifier.fillMaxWidth().padding(top = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.VolumeDown, null, Modifier.size(18.dp), tint = Color.White.copy(alpha = .7f))
                Bar(
                    fraction = vol, height = 24.dp,
                    onChange = {
                        volDrag = true
                        vol = it
                        try {
                            am.setStreamVolume(AudioManager.STREAM_MUSIC, (it * maxVol).roundToInt(), 0)
                        } catch (_: Exception) { }
                    },
                    onDone = { volDrag = false },
                    modifier = Modifier.weight(1f).padding(horizontal = 10.dp)
                )
                Icon(Icons.Filled.VolumeUp, null, Modifier.size(18.dp), tint = Color.White.copy(alpha = .7f))
            }

            // Төменгі 3 белгі: сөз, шығыс құрылғы, кезек
            Row(
                Modifier.fillMaxWidth().padding(top = 20.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(52.dp).clip(CircleShape).clickable {
                        Toast.makeText(ctx, "Скоро", Toast.LENGTH_SHORT).show()
                    },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.ChatBubbleOutline, "Текст", Modifier.size(28.dp), tint = Color.White)
                    Icon(
                        Icons.Filled.FormatQuote, null,
                        Modifier.size(16.dp).offset(y = (-2).dp), tint = Color.White
                    )
                }
                Box(
                    Modifier.size(52.dp).clip(CircleShape).clickable { openOutputPicker(ctx) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Speaker, "Устройство вывода", Modifier.size(28.dp), tint = Color.White)
                }
                Box(
                    Modifier.size(52.dp).clip(CircleShape).clickable {
                        Toast.makeText(ctx, "Скоро", Toast.LENGTH_SHORT).show()
                    },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Filled.FormatListBulleted, "Очередь", Modifier.size(28.dp), tint = Color.White)
                }
            }
        }
    }

    if (showPl) {
        AddToPlaylistDialog(
            trackId = track.id, store = store,
            onNew = { showPl = false; showNew = true },
            onDismiss = { showPl = false },
        )
    }
    if (showNew) {
        NameDialog(
            title = "Новый плейлист", initial = "", confirmText = "Готово",
            onConfirm = { name ->
                val id = store.create(name)
                store.setTracks(id, listOf(track.id))
                showNew = false
            },
            onDismiss = { showNew = false },
        )
    }
}

/** Жіңішке сызық: прогресс және дыбыс үшін. Басқанда қалыңдайды. */
@Composable
private fun Bar(
    fraction: Float,
    height: Dp,
    onChange: (Float) -> Unit,
    onDone: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var w by remember { mutableStateOf(1f) }
    var pressed by remember { mutableStateOf(false) }
    val th by animateDpAsState(if (pressed) 10.dp else 5.dp, label = "bar")
    val change by rememberUpdatedState(onChange)
    val done by rememberUpdatedState(onDone)
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .onSizeChanged { w = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    pressed = true
                    var x = down.position.x
                    change((x / w).coerceIn(0f, 1f))
                    do {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull() ?: break
                        x = ch.position.x
                        change((x / w).coerceIn(0f, 1f))
                        ch.consume()
                    } while (ev.changes.any { it.pressed })
                    pressed = false
                    done((x / w).coerceIn(0f, 1f))
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(th)
                .clip(RoundedCornerShape(5.dp))
                .background(Color.White.copy(alpha = .26f))
        ) {
            Box(
                Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(Color.White.copy(alpha = .92f))
            )
        }
    }
}

@Composable
private fun CtlBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, size: Dp, onClick: () -> Unit) {
    Box(
        Modifier.size(size + 18.dp).clip(CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, desc, Modifier.size(size), tint = Color.White)
    }
}

@Composable
private fun Wave(color: Color) {
    Canvas(Modifier.size(13.dp, 10.dp)) {
        val sx = size.width / 16f
        val sy = size.height / 12f
        val xs = floatArrayOf(0f, 3f, 6f, 9f, 12f)
        val hs = floatArrayOf(4f, 8f, 12f, 8f, 4f)
        for (i in 0 until 5) {
            drawRoundRect(
                color = color,
                topLeft = Offset(xs[i] * sx, (12f - hs[i]) / 2f * sy),
                size = Size(1.6f * sx, hs[i] * sy),
                cornerRadius = CornerRadius(.8f * sx)
            )
        }
    }
}

@Composable
private fun QualityBadge(q: String) {
    when (q) {
        "" -> {}
        "HIRES" -> Row(
            Modifier
                .height(20.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xC734343C))
                .padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Wave(Color.White)
            Spacer(Modifier.width(5.dp))
            Text("Hi-Res Lossless", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        "LOSSLESS" -> Row(verticalAlignment = Alignment.CenterVertically) {
            Wave(Color.White.copy(alpha = .82f))
            Spacer(Modifier.width(4.dp))
            Text("Lossless", color = Color.White.copy(alpha = .82f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        else -> Text(q, color = Color.White.copy(alpha = .82f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AddToPlaylistDialog(
    trackId: String,
    store: PlaylistStore,
    onNew: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF2C2C30),
        title = { Text("Добавить в плейлист", color = Color.White, fontWeight = FontWeight.ExtraBold) },
        text = {
            LazyColumn(Modifier.heightIn(max = 360.dp)) {
                item {
                    Text(
                        "＋  Новый плейлист", color = Pink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onNew).padding(vertical = 12.dp)
                    )
                }
                items(store.playlists, key = { it.id }) { p ->
                    val has = trackId in p.trackIds
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (!has) store.setTracks(p.id, p.trackIds + trackId)
                                onDismiss()
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            p.name, color = Color.White, fontSize = 17.sp, modifier = Modifier.weight(1f),
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        if (has) Icon(Icons.Filled.Check, null, Modifier.size(20.dp), tint = Color.White)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Отмена", color = Color.White) }
        }
    )
}

/** Мұқабаның орташа түсінен қараңғы фон шығарады (эталондағы --tint). */
@Composable
private fun rememberTint(t: Track): Color {
    val small = rememberCover(t.coverPath, 64)
    val target = remember(small, t.artist) {
        if (small == null) {
            Color.hsv((abs(t.artist.hashCode()) % 360).toFloat(), .35f, .17f)
        } else {
            try {
                val b = Bitmap.createScaledBitmap(small.asAndroidBitmap(), 8, 8, true)
                val px = IntArray(64)
                b.getPixels(px, 0, 8, 0, 0, 8, 8)
                var r = 0.0; var g = 0.0; var bl = 0.0; var n = 0.0
                for (p in px) {
                    val rr = (p shr 16) and 255
                    val gg = (p shr 8) and 255
                    val bb = p and 255
                    val w = 1.0 + (maxOf(rr, gg, bb) - minOf(rr, gg, bb)) / 64.0
                    r += rr * w; g += gg * w; bl += bb * w; n += w
                }
                Color(
                    (r / n * .42).roundToInt().coerceIn(0, 255),
                    (g / n * .42).roundToInt().coerceIn(0, 255),
                    (bl / n * .42).roundToInt().coerceIn(0, 255)
                )
            } catch (_: Exception) {
                Color(0xFF27282C)
            }
        }
    }
    return animateColorAsState(target, tween(600), label = "tint").value
}

/**
 * Файл түрін анықтайды: "HIRES" (FLAC/WAV, 48 кГц-тен жоғары), "LOSSLESS",
 * әйтпесе формат аты (MP3, M4A...).
 */
private suspend fun audioQuality(ctx: Context, uriStr: String): String = withContext(Dispatchers.IO) {
    val uri = Uri.parse(uriStr)
    var name = ""
    try {
        ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) name = it.getString(0) ?: ""
        }
    } catch (_: Exception) { }
    val ext = name.substringAfterLast('.', "").lowercase()
    var mime = ""
    var rate = 0
    try {
        val ex = MediaExtractor()
        try {
            ex.setDataSource(ctx, uri, null)
            if (ex.trackCount > 0) {
                val f = ex.getTrackFormat(0)
                mime = f.getString(MediaFormat.KEY_MIME) ?: ""
                if (f.containsKey(MediaFormat.KEY_SAMPLE_RATE)) rate = f.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            }
        } finally {
            ex.release()
        }
    } catch (_: Exception) { }
    val lossless = ext in setOf("flac", "wav", "aiff", "aif", "alac", "ape", "wv") ||
        mime.contains("flac") || mime.contains("alac") || mime == "audio/raw"
    when {
        lossless && rate > 48000 -> "HIRES"
        lossless -> "LOSSLESS"
        else -> ext.uppercase()
    }
}

/** Android-тың шығыс құрылғы (динамик/Bluetooth) таңдау панелін ашуға тырысады. */
private fun openOutputPicker(ctx: Context) {
    val list = ArrayList<Intent>()
    if (Build.VERSION.SDK_INT >= 29) list += Intent(Settings.Panel.ACTION_VOLUME)
    list += Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
    for (i in list) {
        try {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
            return
        } catch (_: Exception) { }
    }
}
