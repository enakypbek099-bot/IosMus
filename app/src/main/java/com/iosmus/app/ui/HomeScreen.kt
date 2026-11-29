package com.iosmus.app.ui

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iosmus.app.data.Track

/**
 * Главная: "Исполнители" (үлкен шыны карточкалар) + жанр қатарлары.
 * Домалақ автор қатары жоқ; карточканы басса — сол автордың әндері ашылады.
 */
@Composable
fun HomeScreen(
    tracks: List<Track>,
    bottomPad: Dp,
    onAdd: () -> Unit,
    onOpenArtist: (String) -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = bottomPad)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                "Главная", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f).padding(top = 4.dp)
            )
            GearButton(onClick = onAdd)
        }

        Text(
            "Исполнители", color = Color(0xFF97939F), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(start = 16.dp, top = 2.dp, bottom = if (tracks.isEmpty()) 0.dp else 12.dp)
        )

        if (tracks.isEmpty()) {
            EmptyCard(onAdd)
            return@Column
        }

        val artists = tracks.groupBy { it.artist }
        val cardW = minOf(LocalConfiguration.current.screenWidthDp * 0.8f, 340f).dp
        val heroState = rememberLazyListState()
        LazyRow(
            state = heroState,
            flingBehavior = rememberSnapFlingBehavior(heroState),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(artists.entries.toList().take(10), key = { it.key }) { (artist, list) ->
                HeroCard(artist, list, cardW) { onOpenArtist(artist) }
            }
        }

        // Жанр қатарлары (өлшемдері бұрынғыдай: шаршы 122dp)
        tracks.groupBy { ruGenre(it.genre) }.forEach { (genre, list) ->
            Text(
                genre, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 16.dp, top = 26.dp, bottom = 12.dp)
            )
            LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(list.size, key = { list[it].id }) { i ->
                    SquareCard(list[i]) { onPlay(list, i) }
                }
            }
        }
    }
}

@Composable
private fun HeroCard(artist: String, list: List<Track>, w: Dp, onClick: () -> Unit) {
    val h = w * 6f / 5f
    val top = list.firstOrNull { it.coverPath != null } ?: list.first()
    val cover = rememberCover(top.coverPath, 900)
    val shape = RoundedCornerShape(28.dp)
    val capShape = RoundedCornerShape(22.dp)

    Box(
        Modifier
            .width(w)
            .height(h)
            .clip(shape)
            .background(coverBrush(artist))
            .border(1.dp, Color.White.copy(alpha = .12f), shape)
            .clickable(onClick = onClick)
    ) {
        if (cover != null) {
            Image(cover, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Text(
                artist.take(1).uppercase(), color = Color.White.copy(alpha = .85f),
                fontSize = 120.sp, fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.align(Alignment.Center)
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    colorStops = arrayOf(0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = .38f))
                )
            )
        )

        // Шыны панель: астындағы мұқабаның бұлдыратылған көшірмесі + ақ жылтыр
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(10.dp)
                .fillMaxWidth()
                .height(88.dp)
                .clip(capShape)
        ) {
            if (cover != null && Build.VERSION.SDK_INT >= 31) {
                Image(
                    cover, null, contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .requiredSize(w, h)
                        .offset(y = 10.dp)
                        .blur(22.dp, BlurredEdgeTreatment.Unbounded)
                )
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(Color.White.copy(alpha = .30f), Color.White.copy(alpha = .12f))))
                    .border(1.dp, Color.White.copy(alpha = .35f), capShape)
            )
            Column(Modifier.padding(horizontal = 16.dp, vertical = 11.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    Text(
                        "Из вашей медиатеки", color = Color.White.copy(alpha = .72f),
                        fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f)
                    )
                    Text(
                        plr(list.size), color = Color.White.copy(alpha = .85f),
                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    top.title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    artist, color = Color.White.copy(alpha = .85f), fontSize = 17.sp,
                    fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SquareCard(t: Track, onClick: () -> Unit) {
    val cover = rememberCover(t.coverPath, 400)
    val shape = RoundedCornerShape(13.dp)
    Column(Modifier.width(122.dp).clickable(onClick = onClick)) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f).clip(shape).background(coverBrush(t.title)),
            contentAlignment = Alignment.Center
        ) {
            if (cover != null) Image(cover, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Text("♪", color = Color.White.copy(alpha = .9f), fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
        }
        Text(
            t.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            t.artist, color = Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}

/** Эталондағы 44dp дөңгелек шестерня батырмасы (.gear.matte-s). */
@Composable
private fun GearButton(onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = .09f))
            .border(1.dp, Color.White.copy(alpha = .16f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { GearIcon() }
}

@Composable
private fun EmptyCard(onAdd: () -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 30.dp)
            .clip(shape)
            .background(Color(0xD91E1E22))
            .border(1.dp, Color.White.copy(alpha = .07f), shape)
            .padding(horizontal = 18.dp, vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Здесь пока пусто.\nДобавьте свои треки с телефона.",
            color = Muted, fontSize = 14.sp, lineHeight = 17.sp, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        val pill = RoundedCornerShape(22.dp)
        Row(
            Modifier
                .clip(pill)
                .background(Color.White.copy(alpha = .20f))
                .border(1.dp, Color.White.copy(alpha = .28f), pill)
                .clickable(onClick = onAdd)
                .height(44.dp)
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Add, null, Modifier.size(18.dp), tint = Color.White)
            Spacer(Modifier.width(8.dp))
            Text("Добавить музыку", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}
