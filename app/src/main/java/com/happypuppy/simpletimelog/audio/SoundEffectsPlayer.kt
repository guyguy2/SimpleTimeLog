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
    @Volatile
    private var soundPool: SoundPool? = null
    private val sampleIds = ConcurrentHashMap<SoundCue, Int>()
    private val loadedIds = HashSet<Int>()
    private val pendingPlayIds = HashSet<Int>()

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

    internal fun shouldPlayImmediatelyOrQueue(sampleId: Int): Boolean {
        if (sampleId <= 0) return false
        return synchronized(lock) {
            if (sampleId in loadedIds) {
                true
            } else {
                pendingPlayIds.add(sampleId)
                false
            }
        }
    }

    internal fun onSampleLoadComplete(sampleId: Int, status: Int): Boolean {
        if (sampleId <= 0) return false
        return synchronized(lock) {
            if (status == 0) {
                loadedIds.add(sampleId)
                pendingPlayIds.remove(sampleId)
            } else {
                pendingPlayIds.remove(sampleId)
                false
            }
        }
    }

    private fun playInternal(cue: SoundCue) {
        val pool = ensureInitialized() ?: return
        val sampleId = sampleIds[cue] ?: return
        if (sampleId == 0) return
        if (shouldPlayImmediatelyOrQueue(sampleId)) {
            runCatching { pool.play(sampleId, VOLUME, VOLUME, 1, 0, 1.0f) }
        }
    }

    private fun ensureInitialized(): SoundPool? {
        soundPool?.let { return it }
        synchronized(lock) {
            soundPool?.let { return it }
            val pool = runCatching {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                SoundPool.Builder()
                    .setMaxStreams(MAX_STREAMS)
                    .setAudioAttributes(attrs)
                    .build()
            }.getOrNull() ?: return null

            pool.setOnLoadCompleteListener { sp, sampleId, status ->
                if (onSampleLoadComplete(sampleId, status)) {
                    runCatching { sp.play(sampleId, VOLUME, VOLUME, 1, 0, 1.0f) }
                }
            }
            loadSample(pool, SoundCue.START, R.raw.sfx_start)
            loadSample(pool, SoundCue.STOP, R.raw.sfx_stop)
            loadSample(pool, SoundCue.STAMP, R.raw.sfx_stamp)
            loadSample(pool, SoundCue.ASSIGN, R.raw.sfx_assign)
            loadSample(pool, SoundCue.UNDO, R.raw.sfx_undo)
            soundPool = pool
            return pool
        }
    }

    private fun loadSample(pool: SoundPool, cue: SoundCue, resId: Int) {
        val sampleId = runCatching { pool.load(context, resId, 1) }.getOrDefault(0)
        if (sampleId != 0) {
            sampleIds[cue] = sampleId
        }
    }

    companion object {
        private const val MAX_STREAMS = 3
        private const val VOLUME = 0.55f
    }
}
