package com.iosmus.app.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iosmus.app.data.Library
import com.iosmus.app.player.PlayerController

@Composable
fun MainScreen(lib: Library, player: PlayerController) {
    var tab by remember { mutableStateOf(Tab.Home) }
    var artist by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = artist != null) { artist = null }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) lib.import(uris)
    }
    val addMusic = { picker.launch(arrayOf("audio/*", "application/ogg", "application/octet-stream")) }

    val tracks = lib.tracks
    val current = tracks.firstOrNull { it.id == player.currentId }
    val bottomPad = 190.dp

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF050308))
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        listOf(Color(0xCC8C1634), Color.Transparent),
                        center = Offset(0f, 0f), radius = size.width * 0.9f
                    )
                )
                drawRect(
                    Brush.radialGradient(
                        listOf(Color(0x99462AA5), Color.Transparent),
                        center = Offset(size.width, size.height * 0.42f), radius = size.width * 0.8f
                    )
                )
            }
    ) {
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
            when (tab) {
                Tab.Home -> {
                    val a = artist
                    if (a == null) {
                        HomeScreen(
                            tracks = tracks, bottomPad = bottomPad,
                            onAdd = { addMusic() },
                            onOpenArtist = { artist = it },
                            onPlay = { l, i -> player.play(l, i) },
                        )                Tab.Search -> SearchScreen(
                    tracks = tracks, currentId = player.currentId,
                    bottomPad = bottomPad,
                    onToggleFav = { lib.toggleFav(it) },
                    onPlay = { l, i -> player.play(l, i) },
                )
                    } else {
                        ArtistScreen(
                            artist = a, list = tracks.filter { it.artist == a },
                            currentId = player.currentId, bottomPad = bottomPad,
                            onBack = { artist = null },
                            onPlay = { l, i -> player.play(l, i) },
                        )
                    }
                }
                Tab.Library -> LibraryScreen(
                    tracks = tracks, currentId = player.currentId, shuffle = player.shuffle,
                    bottomPad = bottomPad,
                    onAdd = { addMusic() },
                    onToggleShuffle = { player.toggleShuffle() },
                    onToggleFav = { lib.toggleFav(it) },
                    onPlay = { l, i -> player.play(l, i) },
                )
                else -> Placeholder(tab.label)
            }
        }

        Column(
            Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            MiniPlayer(
                current = current, isPlaying = player.isPlaying,
                onToggle = { player.toggle() }, onPrev = { player.previous() }, onNext = { player.next() }
            )
            Spacer(Modifier.height(8.dp))
            BottomBar(tab) { tab = it; artist = null }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun Placeholder(name: String) {
    Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
        Text("$name — келесі қадамда", color = Color(0xFF97939F), fontSize = 16.sp)
    }
}
