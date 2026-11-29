package com.iosmus.app.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.iosmus.app.data.Library
import com.iosmus.app.data.LyricsStore
import com.iosmus.app.data.PlaylistStore
import com.iosmus.app.player.PlayerController

@Composable
fun MainScreen(lib: Library, player: PlayerController) {
    var tab by remember { mutableStateOf(Tab.Home) }
    var artist by remember { mutableStateOf<String?>(null) }
    var openPl by remember { mutableStateOf<String?>(null) }
    var showNow by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }

    val appCtx = LocalContext.current.applicationContext
    val store = remember { PlaylistStore(appCtx) }
    val lyricsStore = remember { LyricsStore(appCtx) }

    BackHandler(enabled = artist != null || openPl != null) {
        if (artist != null) artist = null else openPl = null
    }
    // Now Playing ашық болса — "артқа" алдымен соны жабады
    BackHandler(enabled = showNow) { showNow = false }
    // Текст беті ең үстінде: "артқа" алдымен соны жабады
    BackHandler(enabled = showLyrics) { showLyrics = false }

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
                Tab.Playlists -> {
                    val id = openPl
                    if (id == null) {
                        PlaylistsScreen(
                            tracks = tracks, playlists = store.playlists,
                            bottomPad = bottomPad,
                            onOpen = { openPl = it },
                            onCreate = { openPl = store.create(it) },
                        )
                    } else {
                        PlaylistScreen(
                            id = id, tracks = tracks, store = store,
                            currentId = player.currentId, shuffle = player.shuffle,
                            bottomPad = bottomPad,
                            onBack = { openPl = null },
                            onToggleShuffle = { player.toggleShuffle() },
                            onToggleFav = { lib.toggleFav(it) },
                            onPlay = { l, i -> player.play(l, i) },
                        )
                    }
                }
                Tab.Search -> SearchScreen(
                    tracks = tracks, currentId = player.currentId,
                    bottomPad = bottomPad,
                    onToggleFav = { lib.toggleFav(it) },
                    onPlay = { l, i -> player.play(l, i) },
                )
            }
        }

        Column(
            Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            MiniPlayer(
                current = current, isPlaying = player.isPlaying,
                onToggle = { player.toggle() }, onPrev = { player.previous() }, onNext = { player.next() },
                onOpen = { if (current != null) showNow = true },
            )
            Spacer(Modifier.height(8.dp))
            BottomBar(tab) { tab = it; artist = null; openPl = null }
            Spacer(Modifier.height(10.dp))
        }

        if (current != null) {
            // Now Playing — барлығының үстінен төменнен жоғары сырғиды
            AnimatedVisibility(
                visible = showNow,
                enter = slideInVertically(tween(420)) { it },
                exit = slideOutVertically(tween(320)) { it },
            ) {
                NowPlayingScreen(
                    track = current,
                    isPlaying = player.isPlaying,
                    player = player,
                    store = store,
                    onToggleFav = { lib.toggleFav(it) },
                    onClose = { showNow = false },
                    onLyrics = { showLyrics = true },
                )
            }

            // Текст беті — Now Playing үстінде
            AnimatedVisibility(
                visible = showLyrics,
                enter = slideInVertically(tween(380)) { it },
                exit = slideOutVertically(tween(300)) { it },
            ) {
                LyricsScreen(
                    track = current,
                    isPlaying = player.isPlaying,
                    player = player,
                    store = lyricsStore,
                    onBack = { showLyrics = false },
                )
            }
        }
    }
}
