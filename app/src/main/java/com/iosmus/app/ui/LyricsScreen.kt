package com.iosmus.app.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Speaker
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iosmus.app.data.LrcParser
import com.iosmus.app.data.Lyrics
import com.iosmus.app.data.LyricsStore
import com.iosmus.app.data.Track
import com.iosmus.app.player.PlayerController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

/** Текст (караоке) беті: LRC бойынша жолдар ойынмен бірге жүреді. */
@Composable
fun LyricsScreen(
    track: Track,
    isPlaying: Boolean,
    player: PlayerController,
    store: LyricsStore,
    onBack: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val cover = rememberCover(track.coverPath, 200)

    var raw by remember(track.id) { mutableStateOf<String?>(null) }
    var loading by remember(track.id) { mutableStateOf(true) }
    var menu by remember { mutableStateOf(false) }
    var showPaste by remember { mutableStateOf(false) }

    fun findOnline(manual: Boolean) {
        scope.launch {
            loading = true
            val r = store.fetch(track)
            if (r != null) {
                store.save(track.id, r)
                raw = r
            } else if (manual) {
                Toast.makeText(ctx, "Текст не найден", Toast.LENGTH_SHORT).show()
            }
            loading = false
        }
    }

    LaunchedEffect(track.id) {
        loading = true
        val saved = store.load(track.id)
        if (saved != null) { raw = saved; loading = false } else findOnline(false)
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val txt = withContext(Dispatchers.IO) {
                try {
                    ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                } catch (_: Exception) { null }
            }
            if (!txt.isNullOrBlank()) { store.save(track.id, txt); raw = txt }
            else Toast.makeText(ctx, "Не удалось прочитать файл", Toast.LENGTH_SHORT).show()
        }
    }

    // Прогресс
    var pos by remember { mutableLongStateOf(0L) }
    var dur by remember { mutableLongStateOf(track.durationMs) }
    var seeking by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(track.id) {
        while (true) {
            pos = player.positionMs()
            val d = player.durationMs()
            dur = if (d > 0) d else track.durationMs
            delay(120)
        }
    }
    val frac = seeking ?: if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f
    val shownPos = seeking?.let { (it * dur).toLong() } ?: pos

    val lyrics = remember(raw) { raw?.let { LrcParser.parse(it) } }
    val active = if (lyrics != null && lyrics.synced) {
        lyrics.lines.indexOfLast { it.timeMs <= pos + 250 }
    } else -1

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF07070C))
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        listOf(Color(0x8C2D2064), Color.Transparent),
                        center = Offset(size.width * 0.9f, size.height * 0.78f),
                        radius = size.width * 0.8f
                    )
                )
            }
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            // ---------- Жоғарғы жол ----------
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.KeyboardArrowDown, "Закрыть", Modifier.size(32.dp), tint = Color.White)
                }
                Box(
                    Modifier
                        .padding(start = 4.dp)
                        .size(44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(coverBrush(track.artist)),
                    contentAlignment = Alignment.Center
                ) {
                    if (cover != null) Image(cover, null, Modifier.size(44.dp), contentScale = ContentScale.Crop)
                    else Text(
                        track.artist.take(1).uppercase().ifEmpty { "♪" },
                        color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp
                    )
                }
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(
                        track.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        track.artist, color = Color.White.copy(alpha = .6f), fontSize = 14.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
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
                            text = { Text("Найти текст онлайн", color = Color.White) },
                            onClick = { menu = false; findOnline(true) }
                        )
                        DropdownMenuItem(
                            text = { Text("Вставить текст / LRC", color = Color.White) },
                            onClick = { menu = false; showPaste = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Файл .lrc", color = Color.White) },
                            onClick = { menu = false; picker.launch(arrayOf("*/*")) }
                        )
                        if (raw != null) {
                            DropdownMenuItem(
                                text = { Text("Удалить текст", color = Color.White) },
                                onClick = {
                                    menu = false
                                    scope.launch { store.delete(track.id); raw = null }
                                }
                            )
                        }
                    }
                }
            }

            // ---------- Мәтін аймағы ----------
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val area = maxHeight
                if (lyrics == null || lyrics.lines.isEmpty()) {
                    Column(
                        Modifier.fillMaxSize().padding(horizontal = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            if (loading) "Ищем текст…" else "Текст не найден",
                            color = Color.White.copy(alpha = .7f), fontSize = 20.sp,
                            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
                        )
                        if (!loading) {
                            Row(
                                Modifier.padding(top = 18.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PillButton("Найти онлайн") { findOnline(true) }
                                PillButton("Вставить текст") { showPaste = true }
                            }
                        }
                    }
                } else {
                    LyricsList(
                        lyrics = lyrics, active = active, viewportH = area,
                        onSeek = { ms -> player.seekTo(ms); pos = ms },
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                            .drawWithContent {
                                drawContent()
                                drawRect(
                                    Brush.verticalGradient(
                                        0f to Color.Transparent,
                                        0.1f to Color.Black,
                                        0.88f to Color.Black,
                                        1f to Color.Transparent
                                    ),
                                    blendMode = BlendMode.DstIn
                                )
                            }
                    )
                }
            }

            // ---------- Төменгі панель ----------
            Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 18.dp)) {
                Bar(
                    fraction = frac, height = 30.dp,
                    onChange = { seeking = it },
                    onDone = { f ->
                        val target = (f * dur).toLong()
                        player.seekTo(target)
                        pos = target
                        seeking = null
                    }
                )
                Box(Modifier.fillMaxWidth()) {
                    Text(
                        fmtTime(shownPos), color = Color.White.copy(alpha = .6f), fontSize = 12.sp,
                        modifier = Modifier.align(Alignment.CenterStart)
                    )
                    Text(
                        "-" + fmtTime((dur - shownPos).coerceAtLeast(0L)),
                        color = Color.White.copy(alpha = .6f), fontSize = 12.sp,
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 10.dp),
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
                // Төменгі 3 белгі: мәтін (қосулы), шығыс құрылғы, кезек
                Row(
                    Modifier.fillMaxWidth().padding(top = 14.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = .28f))
                            .clickable(onClick = onBack),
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
    }

    if (showPaste) {
        PasteDialog(
            initial = raw.orEmpty(),
            onSave = { txt ->
                showPaste = false
                scope.launch {
                    if (txt.isBlank()) { store.delete(track.id); raw = null }
                    else { store.save(track.id, txt); raw = txt }
                }
            },
            onDismiss = { showPaste = false }
        )
    }
}

@Composable
private fun LyricsList(
    lyrics: Lyrics,
    active: Int,
    viewportH: Dp,
    onSeek: (Long) -> Unit,
    modifier: Modifier,
) {
    val state = rememberLazyListState()
    val synced = lyrics.synced
    LaunchedEffect(active) {
        if (synced && active >= 0) state.animateScrollToItem(active)
    }
    LazyColumn(
        state = state,
        modifier = modifier,
        contentPadding = PaddingValues(
            start = 24.dp, end = 24.dp,
            top = if (synced) viewportH * 0.3f else 16.dp,
            bottom = if (synced) viewportH * 0.7f else 40.dp
        )
    ) {
        itemsIndexed(lyrics.lines) { i, line ->
            LyricRow(line.text, i, active, synced) { onSeek(line.timeMs) }
        }
    }
}

@Composable
private fun LyricRow(text: String, i: Int, active: Int, synced: Boolean, onClick: () -> Unit) {
    val target = if (!synced) 0.92f else when (abs(i - active)) {
        0 -> 1f
        1 -> 0.5f
        2 -> 0.35f
        else -> 0.25f
    }
    val a by animateFloatAsState(target, tween(350), label = "lyA")
    val s by animateFloatAsState(if (!synced || i == active) 1f else 0.93f, tween(350), label = "lyS")
    Text(
        text.ifEmpty { "♪" },
        color = Color.White.copy(alpha = a),
        fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.ExtraBold,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = s; scaleY = s }
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = synced, onClick = onClick)
            .padding(vertical = 10.dp)
    )
}

@Composable
private fun PillButton(label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(alpha = .14f))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Text(label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PasteDialog(initial: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var txt by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF2C2C30),
        titleContentColor = Color.White,
        title = { Text("Текст песни") },
        text = {
            OutlinedTextField(
                value = txt, onValueChange = { txt = it },
                placeholder = { Text("Вставьте текст или LRC\n[00:12.30] строка песни", color = Muted) },
                minLines = 6, maxLines = 10,
                modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                    cursorColor = Pink, focusedBorderColor = Pink, unfocusedBorderColor = Muted
                )
            )
        },
        confirmButton = { TextButton(onClick = { onSave(txt) }) { Text("Сохранить", color = Pink) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена", color = Muted) } }
    )
}
