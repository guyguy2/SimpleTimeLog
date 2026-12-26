package com.happypuppy.simpletimelog.audio

import android.media.AudioManager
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
}
