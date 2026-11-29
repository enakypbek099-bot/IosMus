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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iosmus.app.data.Track

/**
 * Медиатека: барлық әндер (қосылған тәртіппен), "Добавить музыку",
 * "Перемешать" (қосулы/өшірулі ауыстырғыш) және әр ән алдында ★.
 */
@Composable
fun LibraryScreen(
    tracks: List<Track>,
    currentId: String?,
    shuffle: Boolean,
    bottomPad: Dp,
    onAdd: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleFav: (String) -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPad)
    ) {
        item {
            Column {
                Text(
                    "Медиатека", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp)
                )
                Text(
                    plr(tracks.size), color = Muted, fontSize = 16.sp,
                    modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 12.dp)
                )
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PillButton(Icons.Filled.Add, "Добавить музыку", false, onAdd, Modifier.weight(1f))
                    PillButton(Icons.Filled.Shuffle, "Перемешать", shuffle, onToggleShuffle, Modifier.weight(1f))
                }
            }
        }
        itemsIndexed(tracks, key = { _, t -> t.id }) { i, t ->
            TrackRow(
                t = t,
                showDivider = i > 0,
                playing = t.id == currentId,
                onFav = { onToggleFav(t.id) },
                onClick = { onPlay(tracks, i) },
            )
        }
    }
}

/** Ақшыл матовый таблетка. [active] болса — ақ түсті (басылып тұр). */
@Composable
private fun PillButton(
    icon: ImageVector,
    text: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val shape = RoundedCornerShape(22.dp)
    val fg = if (active) Color(0xFF111111) else Color.White
    Row(
        modifier
            .height(44.dp)
            .clip(shape)
            .background(if (active) Color.White else Color.White.copy(alpha = .20f))
            .border(1.dp, Color.White.copy(alpha = if (active) 1f else .28f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, Modifier.size(18.dp), tint = fg)
        Spacer(Modifier.width(8.dp))
        Text(
            text, color = fg, fontSize = 15.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TrackRow(
    t: Track,
    showDivider: Boolean,
    playing: Boolean,
    onFav: () -> Unit,
    onClick: () -> Unit,
) {
    val cover = rememberCover(t.coverPath, 200)
    Box(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 9.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // ★ — ақ түсті: таңдаулы болса толтырылған, болмаса тек контур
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
        }
        // Бөлгіш сызық мәтіннің басынан басталады (16 + 34 + 12 + 56 + 12 = 130dp)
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
