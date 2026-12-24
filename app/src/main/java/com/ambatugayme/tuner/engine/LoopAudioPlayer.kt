package com.ambatugayme.tuner.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.ambatugayme.tuner.R

class LoopAudioPlayer(context: Context) {

    private val appContext = context.applicationContext
    private var player: MediaPlayer? = null

    private fun ensurePlayer(): MediaPlayer? {
        if (player != null) return player
        return runCatching {
            val mp = MediaPlayer.create(appContext, R.raw.bgm) ?: return@runCatching null
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            mp.isLooping = true
            player = mp
            mp
        }.getOrNull()
    }

    fun play() {
        runCatching {
            val mp = ensurePlayer() ?: return
            if (!mp.isPlaying) mp.start()
        }
    }

    fun pause() {
        runCatching {
            if (player?.isPlaying == true) player?.pause()
        }
    }

    fun release() {
        runCatching {
            player?.stop()
            player?.release()
        }
        player = null
    }
}
