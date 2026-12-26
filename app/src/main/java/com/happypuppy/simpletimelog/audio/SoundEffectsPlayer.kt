package com.happypuppy.simpletimelog.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import com.happypuppy.simpletimelog.R
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

enum class SoundCue {
    START,
    STOP,
    STAMP,
    ASSIGN,
    UNDO,
}

interface SoundPlayer {
    fun play(cue: SoundCue, enabled: Boolean)
    fun playPreview(cue: SoundCue = SoundCue.START)
}

internal fun shouldPlaySound(enabled: Boolean, ringerMode: Int): Boolean =
    enabled && ringerMode == AudioManager.RINGER_MODE_NORMAL

/**
 * Lazy, offline-only SoundPool player for subtle timestamp chimes.
 * Never requests audio focus so background music/podcasts keep playing,
 * and silently skips playback when the device is in Silent or Vibrate mode.
 */
@Singleton
class SoundEffectsPlayer @Inject constructor(
    @ApplicationContext private val context: Context,
) : SoundPlayer {

    private val lock = Any()
    private var soundPool: SoundPool? = null
    private val sampleIds = ConcurrentHashMap<SoundCue, Int>()
    private val loadedIds = ConcurrentHashMap.newKeySet<Int>()
    private val pendingPlayIds = ConcurrentHashMap.newKeySet<Int>()

    override fun play(cue: SoundCue, enabled: Boolean) {
        if (!canPlayNow(enabled)) return
        playInternal(cue)
    }

    override fun playPreview(cue: SoundCue) {
        if (!canPlayNow(enabled = true)) return
        playInternal(cue)
    }

    private fun canPlayNow(enabled: Boolean): Boolean {
        if (!enabled) return false
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return false
        return shouldPlaySound(enabled = true, ringerMode = audioManager.ringerMode)
    }

    private fun playInternal(cue: SoundCue) {
        val pool = ensureInitialized() ?: return
        val sampleId = sampleIds[cue] ?: return
        if (sampleId in loadedIds) {
            pool.play(sampleId, VOLUME, VOLUME, 1, 0, 1.0f)
        } else {
            pendingPlayIds.add(sampleId)
        }
    }

    private fun ensureInitialized(): SoundPool? {
        soundPool?.let { return it }
        synchronized(lock) {
            soundPool?.let { return it }
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val pool = SoundPool.Builder()
                .setMaxStreams(MAX_STREAMS)
                .setAudioAttributes(attrs)
                .build()
            pool.setOnLoadCompleteListener { sp, sampleId, status ->
                if (status == 0) {
                    loadedIds.add(sampleId)
                    if (pendingPlayIds.remove(sampleId)) {
                        sp.play(sampleId, VOLUME, VOLUME, 1, 0, 1.0f)
                    }
                } else {
                    pendingPlayIds.remove(sampleId)
                }
            }
            sampleIds[SoundCue.START] = pool.load(context, R.raw.sfx_start, 1)
            sampleIds[SoundCue.STOP] = pool.load(context, R.raw.sfx_stop, 1)
            sampleIds[SoundCue.STAMP] = pool.load(context, R.raw.sfx_stamp, 1)
            sampleIds[SoundCue.ASSIGN] = pool.load(context, R.raw.sfx_assign, 1)
            sampleIds[SoundCue.UNDO] = pool.load(context, R.raw.sfx_undo, 1)
            soundPool = pool
            return pool
        }
    }

    companion object {
        private const val MAX_STREAMS = 3
        private const val VOLUME = 0.55f
    }
}
