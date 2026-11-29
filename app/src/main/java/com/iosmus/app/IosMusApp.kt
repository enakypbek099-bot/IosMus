package com.iosmus.app

import android.app.Application
import com.iosmus.app.data.Library
import com.iosmus.app.player.PlayerController

/** Қолданба деңгейіндегі бірыңғай объектілер: кітапхана және плеер басқарушысы. */
class IosMusApp : Application() {
    lateinit var library: Library
        private set
    lateinit var player: PlayerController
        private set

    override fun onCreate() {
        super.onCreate()
        library = Library(this)
        player = PlayerController(this)
    }
}
