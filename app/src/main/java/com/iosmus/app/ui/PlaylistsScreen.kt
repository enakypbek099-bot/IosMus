package com.iosmus.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iosmus.app.data.FAV_ID
import com.iosmus.app.data.Playlist
import com.iosmus.app.data.Track
import kotlinx.coroutines.delay

/**
 * Плейлисты беті: "Новый плейлист", "Избранное" және өз плейлисттерің (2 бағанды тор).
 */
@Composable
fun PlaylistsScreen(
    tracks: List<Track>,
    playlists: List<Playlist>,
    bottomPad: Dp,
    onOpen: (String) -> Unit,
    onCreate: (String) -> Unit,
) {
    var showNew by remember { mutableStateOf(false) }
    val byId = tracks.associateBy { it.id }
    val favs = tracks.filter { it.fav }
    val defaultBrush = Brush.verticalGradient(listOf(Color(0xFF5A2D3A), Color(0xFF1D1A1F)))

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 18.dp, bottom = bottomPad),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                "Плейлисты", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        item { NewTile { showNew = true } }
        item {
            CoverTile(
                coverPath = favs.firstOrNull { it.coverPath != null }?.coverPath,
                brush = Brush.linearGradient(listOf(Color(0xFF5B5B66), Color(0xFF1E1E24))),
                title = "Избранное",
                subtitle = plr(favs.size),
                onClick = { onOpen(FAV_ID) },
            ) {
                Icon(Icons.Filled.Star, null, Modifier.size(64.dp), tint = Color.White)
            }
        }
        items(playlists, key = { it.id }) { p ->
            val ts = p.trackIds.mapNotNull { byId[it] }
            CoverTile(
                coverPath = ts.firstOrNull { it.coverPath != null }?.coverPath,
                brush = ts.firstOrNull()?.let { coverBrush(it.title) } ?: defaultBrush,
                title = p.name,
                subtitle = plr(ts.size),
                onClick = { onOpen(p.id) },
            ) {
                Text("♪", color = Color.White.copy(alpha = .85f), fontSize = 54.sp)
            }
        }
    }

    if (showNew) {
        NameDialog(
            title = "Новый плейлист",
            initial = "",
            confirmText = "Готово",
            onConfirm = { showNew = false; onCreate(it) },
            onDismiss = { showNew = false },
        )
    }
}

@Composable
private fun CoverTile(
    coverPath: String?,
    brush: Brush,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    placeholder: @Composable () -> Unit,
) {
    val cover = rememberCover(coverPath, 400)
    Column(Modifier.clickable(onClick = onClick)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(22.dp))
                .background(brush),
            contentAlignment = Alignment.Center
        ) {
            if (cover != null) Image(cover, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else placeholder()
        }
        Text(
            title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp)
        )
        Text(subtitle, color = Muted, fontSize = 15.sp, maxLines = 1)
    }
}

@Composable
private fun NewTile(onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White.copy(alpha = .08f))
                .drawBehind {
                    val sw = 1.5.dp.toPx()
                    drawRoundRect(
                        color = Color.White.copy(alpha = .3f),
                        topLeft = Offset(sw / 2, sw / 2),
                        size = Size(size.width - sw, size.height - sw),
                        cornerRadius = CornerRadius(22.dp.toPx() - sw / 2),
                        style = Stroke(width = sw, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)))
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Add, null, Modifier.size(48.dp), tint = Color.White.copy(alpha = .7f))
        }
        Text(
            "Новый плейлист", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp)
        )
        Text("Создать", color = Muted, fontSize = 15.sp, maxLines = 1)
    }
}

/** Атау енгізетін терезе (жаңа плейлист және атын өзгерту үшін). */
@Composable
fun NameDialog(
    title: String,
    initial: String,
    confirmText: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    val focus = remember { FocusRequester() }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF2C2C30),
        title = { Text(title, color = Color.White, fontWeight = FontWeight.ExtraBold) },
        text = {
            val shape = RoundedCornerShape(14.dp)
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(shape)
                    .background(Color.White.copy(alpha = .12f))
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (text.isEmpty()) Text("Название", color = Muted, fontSize = 17.sp)
                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 17.sp),
                    cursorBrush = SolidColor(Color.White),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onConfirm(text) }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus)
                )
            }
            LaunchedEffect(Unit) {
                delay(150)
                try { focus.requestFocus() } catch (_: Exception) { }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text) }) {
                Text(confirmText, color = Pink, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена", color = Color.White) }
        }
    )
}
