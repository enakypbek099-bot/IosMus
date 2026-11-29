package com.iosmus.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iosmus.app.data.FAV_ID
import com.iosmus.app.data.PlaylistStore
import com.iosmus.app.data.Track

/**
 * Плейлист беті. id == FAV_ID болса — "Избранное" (★ басылған әндер),
 * әйтпесе пайдаланушы плейлисті: ән қосу, ән өшіру, атын өзгерту, плейлистті өшіру.
 */
@Composable
fun PlaylistScreen(
    id: String,
    tracks: List<Track>,
    store: PlaylistStore,
    currentId: String?,
    shuffle: Boolean,
    bottomPad: Dp,
    onBack: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleFav: (String) -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
) {
    val isFav = id == FAV_ID
    val pl = if (isFav) null else store.playlists.firstOrNull { it.id == id }
    val byId = tracks.associateBy { it.id }
    val list: List<Track> =
        if (pl != null) pl.trackIds.mapNotNull { byId[it] } else tracks.filter { it.fav }
    val name = pl?.name ?: "Избранное"

    var menu by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf(0) } // 0 = жоқ, 1 = атын өзгерту, 2 = ән қосу
    val coverTrack = list.firstOrNull { it.coverPath != null }
    val cover = rememberCover(coverTrack?.coverPath, 900)

    // Плейлист өшірілген болса — артқа қайтамыз
    if (!isFav && pl == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPad)
    ) {
        // Жоғарғы жол: артқа + "···" мәзірі
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCircle(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад", tint = Color.White)
                }
                Spacer(Modifier.weight(1f))
                if (pl != null) {
                    Box {
                        GlassCircle(onClick = { menu = true }) {
                            Icon(Icons.Filled.MoreHoriz, "Меню", tint = Color.White)
                        }
                        DropdownMenu(
                            expanded = menu,
                            onDismissRequest = { menu = false },
                            modifier = Modifier.background(Color(0xFF2C2C30))
                        ) {
                            DropdownMenuItem(
                                text = { Text("Добавить музыку", color = Color.White) },
                                onClick = { menu = false; dialog = 2 }
                            )
                            DropdownMenuItem(
                                text = { Text("Переименовать", color = Color.White) },
                                onClick = { menu = false; dialog = 1 }
                            )
                            DropdownMenuItem(
                                text = { Text("Удалить плейлист", color = Color(0xFFFF6B78)) },
                                onClick = { menu = false; store.delete(id); onBack() }
                            )
                        }
                    }
                }
            }
        }

        if (isFav && list.isEmpty()) {
            // Таңдаулы әлі бос
            item {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 36.dp, vertical = 70.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Filled.StarBorder, null, Modifier.size(88.dp), tint = Color.White.copy(alpha = .9f))
                    Text(
                        "Избранное", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(top = 18.dp)
                    )
                    Text(
                        "Добавьте понравившиеся треки.\nНажмите на звёздочку рядом с треком — он появится здесь.",
                        color = Color.White.copy(alpha = .62f), fontSize = 16.sp, textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }
        } else {
            item {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val brush = if (list.isNotEmpty()) coverBrush(list.first().title)
                    else Brush.verticalGradient(listOf(Color(0xFF5A2D3A), Color(0xFF1D1A1F)))
                    Box(
                        Modifier
                            .fillMaxWidth(.72f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(brush),
                        contentAlignment = Alignment.Center
                    ) {
                        if (cover != null) {
                            Image(cover, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        } else if (isFav) {
                            Icon(Icons.Filled.Star, null, Modifier.size(88.dp), tint = Color.White)
                        } else {
                            Text("♪", color = Color.White.copy(alpha = .85f), fontSize = 90.sp)
                        }
                    }
                    Text(
                        name, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 18.dp)
                    )
                    Text(
                        plr(list.size), color = Color.White.copy(alpha = .78f), fontSize = 17.sp,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                    if (pl != null) {
                        Text(
                            "Мой плейлист", color = Color.White.copy(alpha = .6f), fontSize = 13.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    Row(
                        Modifier.padding(top = 16.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RoundBtn(Icons.Filled.Shuffle, shuffle, "Перемешать", onToggleShuffle)
                        Row(
                            Modifier
                                .width(146.dp)
                                .height(40.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color.White)
                                .clickable { if (list.isNotEmpty()) onPlay(list, 0) },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.PlayArrow, null, Modifier.size(18.dp), tint = Color(0xFF222222))
                            Spacer(Modifier.width(6.dp))
                            Text("Играть", color = Color(0xFF222222), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                        if (pl != null) {
                            RoundBtn(Icons.Filled.Add, false, "Добавить музыку") { dialog = 2 }
                        }
                    }
                }
            }
            if (list.isEmpty()) {
                item {
                    Text(
                        "Здесь пока пусто.\nНажмите ＋, чтобы добавить треки.",
                        color = Muted, fontSize = 16.sp, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 20.dp)
                    )
                }
            }
            itemsIndexed(list, key = { _, t -> t.id }) { i, t ->
                PlaylistRow(
                    t = t,
                    showDivider = i > 0,
                    playing = t.id == currentId,
                    onFav = { onToggleFav(t.id) },
                    onClick = { onPlay(list, i) },
                    onRemove = if (pl != null) ({ store.remove(id, t.id) }) else null,
                )
            }
        }
    }

    if (dialog == 1 && pl != null) {
        NameDialog(
            title = "Переименовать плейлист",
            initial = pl.name,
            confirmText = "Готово",
            onConfirm = { store.rename(id, it); dialog = 0 },
            onDismiss = { dialog = 0 },
        )
    }
    if (dialog == 2 && pl != null) {
        PickDialog(
            tracks = tracks,
            initial = pl.trackIds,
            onApply = { store.setTracks(id, it); dialog = 0 },
            onDismiss = { dialog = 0 },
        )
    }
}

@Composable
private fun RoundBtn(icon: ImageVector, active: Boolean, desc: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (active) Color.White else Color.White.copy(alpha = .20f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, desc, Modifier.size(18.dp), tint = if (active) Color(0xFF222222) else Color.White)
    }
}

@Composable
private fun PlaylistRow(
    t: Track,
    showDivider: Boolean,
    playing: Boolean,
    onFav: () -> Unit,
    onClick: () -> Unit,
    onRemove: (() -> Unit)?,
) {
    val cover = rememberCover(t.coverPath, 200)
    var menu by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 9.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(width = 34.dp, height = 40.dp).clickable(onClick = onFav),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (t.fav) Icons.Filled.Star else Icons.Filled.StarBorder,
                    if (t.fav) "Убрать из избранного" else "В избранное",
                    Modifier.size(24.dp), tint = Color.White
                )
            }
            Spacer(Modifier.width(12.dp))
            Box(
                Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)).background(coverBrush(t.title)),
                contentAlignment = Alignment.Center
            ) {
                if (cover != null) Image(cover, null, Modifier.size(56.dp), contentScale = ContentScale.Crop)
                else Text("♪", color = Color.White.copy(alpha = .85f), fontSize = 22.sp)
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(
                    t.title, color = if (playing) Pink else Color.White, fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    t.artist, color = Muted, fontSize = 14.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp)
                )
            }
            if (onRemove != null) {
                Box {
                    Box(
                        Modifier.size(40.dp).clip(CircleShape).clickable { menu = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.MoreHoriz, "Меню", tint = Color.White.copy(alpha = .85f))
                    }
                    DropdownMenu(
                        expanded = menu,
                        onDismissRequest = { menu = false },
                        modifier = Modifier.background(Color(0xFF2C2C30))
                    ) {
                        DropdownMenuItem(
                            text = { Text("Удалить из плейлиста", color = Color(0xFFFF6B78)) },
                            onClick = { menu = false; onRemove() }
                        )
                    }
                }
            }
        }
        if (showDivider) {
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 130.dp)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = .10f))
            )
        }
    }
}

/** Медиатекадан ән таңдайтын терезе (тізімдегі белгілері бар). */
@Composable
private fun PickDialog(
    tracks: List<Track>,
    initial: List<String>,
    onApply: (List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val sel = remember { mutableStateListOf<String>().apply { addAll(initial) } }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF2C2C30),
        title = { Text("Добавить музыку", color = Color.White, fontWeight = FontWeight.ExtraBold) },
        text = {
            if (tracks.isEmpty()) {
                Text("В медиатеке нет треков.", color = Muted)
            } else {
                LazyColumn(Modifier.heightIn(max = 380.dp)) {
                    items(tracks, key = { it.id }) { t ->
                        PickRow(t, t.id in sel) {
                            if (t.id in sel) sel.remove(t.id) else sel.add(t.id)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val keep = initial.filter { it in sel }
                val add = tracks.map { it.id }.filter { it in sel && it !in initial }
                onApply(keep + add)
            }) { Text("Готово", color = Pink, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена", color = Color.White) }
        }
    )
}

@Composable
private fun PickRow(t: Track, on: Boolean, onClick: () -> Unit) {
    val cover = rememberCover(t.coverPath, 120)
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(coverBrush(t.title)),
            contentAlignment = Alignment.Center
        ) {
            if (cover != null) Image(cover, null, Modifier.size(44.dp), contentScale = ContentScale.Crop)
            else Text("♪", color = Color.White.copy(alpha = .85f), fontSize = 18.sp)
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                t.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(t.artist, color = Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(
            Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(if (on) Color.White else Color.Transparent)
                .border(2.dp, Color.White.copy(alpha = if (on) 1f else .5f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (on) Icon(Icons.Filled.Check, null, Modifier.size(16.dp), tint = Color(0xFF111111))
        }
    }
}
