package com.hicham.mediaconvert

import android.app.Application
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async

class App : Application() {

    /** Prépare Python + yt-dlp + ffmpeg (décompression au 1er lancement, quelques secondes). */
    lateinit var engineReady: Deferred<Result<Unit>>
        private set

    override fun onCreate() {
        super.onCreate()
        engineReady = CoroutineScope(SupervisorJob() + Dispatchers.IO).async {
            runCatching {
                YoutubeDL.getInstance().init(this@App)
                FFmpeg.getInstance().init(this@App)
            }
        }
    }
}
