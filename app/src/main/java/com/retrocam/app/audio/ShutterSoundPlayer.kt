package com.retrocam.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.retrocam.app.model.RetroFilter
import java.util.concurrent.ConcurrentHashMap

interface ShutterSoundPlayer {
    fun play(profile: ShutterSoundProfile)
    fun playForFilter(filter: RetroFilter) = play(ShutterSoundProfile.fromFilter(filter))
    fun release()
}

class SoundPoolShutterPlayer(
    context: Context
) : ShutterSoundPlayer {

    private val appContext = context.applicationContext
    private val loadedSoundIds = ConcurrentHashMap.newKeySet<Int>()
    private val soundIdByProfile = HashMap<ShutterSoundProfile, Int>()

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(2)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()
        .apply {
            setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0) {
                    loadedSoundIds.add(sampleId)
                }
            }
        }

    init {
        ShutterSoundProfile.entries.forEach { profile ->
            val id = soundPool.load(appContext, profile.rawResId, 1)
            if (id != 0) {
                soundIdByProfile[profile] = id
            }
        }
    }

    override fun play(profile: ShutterSoundProfile) {
        val soundId = soundIdByProfile[profile] ?: return
        if (soundId in loadedSoundIds) {
            soundPool.play(soundId, 1.0f, 1.0f, 1, 0, 1.0f)
        }
    }

    override fun release() {
        loadedSoundIds.clear()
        soundIdByProfile.clear()
        soundPool.release()
    }
}
