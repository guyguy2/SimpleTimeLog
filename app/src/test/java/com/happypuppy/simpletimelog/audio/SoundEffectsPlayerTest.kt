package com.happypuppy.simpletimelog.audio

import android.content.Context
import android.media.AudioManager
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundEffectsPlayerTest {

    @Test
    fun shouldPlaySoundOnlyWhenEnabledAndRingerNormal() {
        assertTrue(shouldPlaySound(enabled = true, ringerMode = AudioManager.RINGER_MODE_NORMAL))
        assertFalse(shouldPlaySound(enabled = false, ringerMode = AudioManager.RINGER_MODE_NORMAL))
        assertFalse(shouldPlaySound(enabled = true, ringerMode = AudioManager.RINGER_MODE_VIBRATE))
        assertFalse(shouldPlaySound(enabled = true, ringerMode = AudioManager.RINGER_MODE_SILENT))
    }

    @Test
    fun loadStateQueuesBeforeLoadCompletesAndIgnoresZeroSampleIds() {
        val player = SoundEffectsPlayer(mockk(relaxed = true))

        assertFalse(player.shouldPlayImmediatelyOrQueue(0))
        assertFalse(player.onSampleLoadComplete(0, status = 0))

        // First play before load queues sampleId = 7.
        assertFalse(player.shouldPlayImmediatelyOrQueue(7))
        // Load completes with status == 0 -> returns true to play the queued sound.
        assertTrue(player.onSampleLoadComplete(7, status = 0))
        // Subsequent plays play immediately.
        assertTrue(player.shouldPlayImmediatelyOrQueue(7))

        // Failed load clears pending without playing.
        assertFalse(player.shouldPlayImmediatelyOrQueue(9))
        assertFalse(player.onSampleLoadComplete(9, status = -1))
        assertFalse(player.shouldPlayImmediatelyOrQueue(9))
    }

    @Test
    fun playCatchesSoundPoolInitializationErrorsWithoutCrashing() {
        val audioManager = mockk<AudioManager>()
        every { audioManager.ringerMode } returns AudioManager.RINGER_MODE_NORMAL
        val context = mockk<Context>()
        every { context.getSystemService(Context.AUDIO_SERVICE) } returns audioManager

        val player = SoundEffectsPlayer(context)
        // In JVM tests without Robolectric, SoundPool.Builder throws; runCatching must absorb it.
        player.play(SoundCue.START, enabled = true)
    }
}
