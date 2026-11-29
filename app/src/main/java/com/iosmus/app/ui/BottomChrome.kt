package com.iosmus.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iosmus.app.data.Track

enum class Tab(val label: String, val icon: ImageVector) {
    Home("Главная", Icons.Filled.Home),
    Library("Медиатека", Icons.Filled.LibraryMusic),
    Playlists("Плейлисты", Icons.AutoMirrored.Filled.QueueMusic),
    Search("Поиск", Icons.Filled.Search),
}

@Composable
fun BottomBar(selected: Tab, onSelect: (Tab) -> Unit) {
    val shape = RoundedCornerShape(31.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .height(62.dp)
            .clip(shape)
            .background(Color(0xE62C2C30))
            .border(1.dp, Color.White.copy(alpha = .10f), shape)
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Tab.values().forEach { t ->
            val on = t == selected
            Column(
                Modifier
                    .clip(RoundedCornerShape(26.dp))
                    .background(if (on) Color.White.copy(alpha = .13f) else Color.Transparent)
                    .clickable { onSelect(t) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(t.icon, t.label, Modifier.size(22.dp), tint = if (on) Pink else Color(0xFFE6E4EC))
                Text(
                    t.label, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    color = if (on) Pink else Color(0xFFE6E4EC)
                )
            }
        }
    }
}

@Composable
fun MiniPlayer(
    current: Track?,
    isPlaying: Boolean,
    onToggle: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onOpen: () -> Unit = {},
) {
    val shape = RoundedCornerShape(31.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .height(62.dp)
            .clip(shape)
            .background(Color(0xCC26262B))
            .border(1.dp, Color.White.copy(alpha = .12f), shape)
            .clickable(onClick = onOpen)
            .padding(start = 7.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val cover = rememberCover(current?.coverPath, 200)
        Box(
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(coverBrush(current?.artist ?: "x")),
            contentAlignment = Alignment.Center
        ) {
            if (cover != null) Image(cover, null, Modifier.size(48.dp), contentScale = ContentScale.Crop)
            else Text(current?.artist?.take(1)?.uppercase() ?: "♪", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
        }
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(
                current?.title ?: "Ничего не играет", color = Color.White, fontSize = 15.sp,
                fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                current?.artist ?: "Добавьте музыку", color = Muted, fontSize = 13.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Icon(Icons.Filled.SkipPrevious, "Назад", Modifier.size(26.dp).clickable(onClick = onPrev), tint = Color.White)
        Icon(
            if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            "Играть", Modifier.padding(horizontal = 12.dp).size(32.dp).clickable(onClick = onToggle), tint = Color.White
        )
        Icon(Icons.Filled.SkipNext, "Далее", Modifier.size(26.dp).clickable(onClick = onNext), tint = Color.White)
    }
}
