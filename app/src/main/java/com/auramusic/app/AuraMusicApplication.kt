package com.auramusic.app

import android.app.Application
import com.auramusic.app.data.download.TrackDownloadManager
import com.auramusic.app.data.network.StreamResolver
import com.auramusic.app.data.network.YouTubeMusicClient
import com.auramusic.app.data.storage.LocalLibraryStore

class AuraMusicApplication : Application() {
    lateinit var libraryStore: LocalLibraryStore
        private set

    lateinit var downloadManager: TrackDownloadManager
        private set

    override fun onCreate() {
        super.onCreate()
        YouTubeMusicClient.init()
        StreamResolver.initialize(this)
        StreamResolver.prewarmAsync()
        libraryStore = LocalLibraryStore(this)
        downloadManager = TrackDownloadManager(this, libraryStore)
    }
}
