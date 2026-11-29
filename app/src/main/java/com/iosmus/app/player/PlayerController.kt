package com.iosmus.app.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.iosmus.app.data.Track
import java.io.File

/** UI мен PlaybackService арасындағы көпір (MediaController). */
class PlayerController(private val ctx: Context) {

    var isPlaying by mutableStateOf(false)
        private set
    var currentId by mutableStateOf<String?>(null)
        private set
    var shuffle by mutableStateOf(false)
        private set

    private var controller: MediaController? = null
    private val pending = ArrayList<(MediaController) -> Unit>()

    init {
        val token = SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))
        val future = MediaController.Builder(ctx, token).buildAsync()
        future.addListener({
            val c = try { future.get() } catch (e: Exception) { return@addListener }
            controller = c
            c.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    this@PlayerController.isPlaying = isPlaying
                }
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    currentId = mediaItem?.mediaId
                }
                override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                    shuffle = shuffleModeEnabled
                }
            })
            isPlaying = c.isPlaying
            shuffle = c.shuffleModeEnabled
            currentId = c.currentMediaItem?.mediaId
            pending.forEach { it(c) }
            pending.clear()
        }, ContextCompat.getMainExecutor(ctx))
    }

    private fun withController(block: (MediaController) -> Unit) {
        val c = controller
        if (c != null) block(c) else pending.add(block)
    }

    fun play(list: List<Track>, index: Int) = withController { c ->
        c.setMediaItems(list.map { it.toMediaItem() }, index, 0L)
        c.prepare()
        c.play()
    }

    fun toggle() = withController { if (it.isPlaying) it.pause() else it.play() }
    fun next() = withController { it.seekToNextMediaItem() }
    fun previous() = withController { it.seekToPreviousMediaItem() }

    /** "Перемешать": қосулы тұрғанда келесі әндер кездейсоқ тәртіппен ойналады. */
    fun toggleShuffle() = withController { it.shuffleModeEnabled = !it.shuffleModeEnabled }

    /** Ағымдағы әннің орны (мс). */
    fun positionMs(): Long = controller?.currentPosition ?: 0L

    /** Ағымдағы әннің ұзақтығы (мс); белгісіз болса 0. */
    fun durationMs(): Long {
        val d = controller?.duration ?: return 0L
        return if (d > 0) d else 0L
    }

    fun seekTo(ms: Long) = withController { it.seekTo(ms) }
}

private fun Track.toMediaItem(): MediaItem {
    val md = MediaMetadata.Builder()
        .setTitle(title)
        .setArtist(artist)
        .setAlbumTitle(album)
        .apply { coverPath?.let { setArtworkUri(Uri.fromFile(File(it))) } }
        .build()
    return MediaItem.Builder()
        .setMediaId(id)
        .setUri(uri)
        .setMediaMetadata(md)
        .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(Uri.parse(uri)).build())
        .build()
}
