package com.iosmus.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iosmus.app.data.Track

/** Автор беті: тек сол автордың әндері. */
@Composable
fun ArtistScreen(
    artist: String,
    list: List<Track>,
    currentId: String?,
    bottomPad: Dp,
    onBack: () -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
) {
    val top = list.firstOrNull { it.coverPath != null } ?: list.firstOrNull()
    val cover = rememberCover(top?.coverPath, 900)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = bottomPad)) {
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                GlassCircle(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад", tint = Color.White)
                }
                Spacer(Modifier.height(18.dp))
                Box(
                    Modifier
                        .fillMaxWidth(.72f)
                        .aspectRatio(1f)
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(22.dp))
                        .background(coverBrush(artist)),
                    contentAlignment = Alignment.Center
                ) {
                    if (cover != null) Image(cover, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else Text(artist.take(1).uppercase(), color = Color.White, fontSize = 90.sp, fontWeight = FontWeight.ExtraBold)
                }
                Text(
                    artist, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(top = 16.dp), maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                Text(plr(list.size), color = Muted, fontSize = 15.sp)
                Row(
                    Modifier
                        .padding(top = 14.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Pink)
                        .clickable { if (list.isNotEmpty()) onPlay(list, 0) }
                        .height(46.dp)
                        .padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.PlayArrow, null, tint = Color.White)
                    Text("  Играть", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        itemsIndexed(list, key = { _, t -> t.id }) { i, t ->
            val c = rememberCover(t.coverPath, 150)
            val playing = t.id == currentId
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onPlay(list, i) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)).background(coverBrush(t.title)),
                    contentAlignment = Alignment.Center
                ) {
                    if (c != null) Image(c, null, Modifier.size(48.dp), contentScale = ContentScale.Crop)
                    else Text("♪", color = Color.White)
                }
                Text(
                    t.title, color = if (playing) Pink else Color.White, fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp)
                )
                if (t.durationMs > 0) Text(fmtTime(t.durationMs), color = Muted, fontSize = 13.sp)
            }
        }
    }
}
