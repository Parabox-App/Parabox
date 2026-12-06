package com.ojhdtapp.parabox.core.util.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioRecorderWaveformTest {

    @Test
    fun normalizeAmplitudeClampsAndIsMonotonic() {
        assertEquals(0.14f, AudioRecorder.normalizeAmplitude(-100), 1e-4f)
        assertEquals(0.14f, AudioRecorder.normalizeAmplitude(0), 1e-4f)
        assertEquals(1.0f, AudioRecorder.normalizeAmplitude(32767), 1e-4f)
        assertEquals(1.0f, AudioRecorder.normalizeAmplitude(50000), 1e-4f)

        var prev = AudioRecorder.normalizeAmplitude(0)
        for (raw in listOf(200, 1000, 4000, 10000, 20000, 32767)) {
            val current = AudioRecorder.normalizeAmplitude(raw)
            assertTrue("Expected monotonic increase at raw=$raw", current > prev)
            prev = current
        }
    }

    @Test
    fun resampleWaveformHandlesEmptyShortExactAndLongInputs() {
        val target = AudioRecorder.WAVEFORM_BAR_COUNT

        val fromEmpty = AudioRecorder.resampleWaveform(emptyList(), target)
        assertEquals(target, fromEmpty.size)
        assertTrue(fromEmpty.all { it in 0.14f..1.0f })

        val fromShort = AudioRecorder.resampleWaveform(listOf(0.2f, 0.8f, 0.4f), target)
        assertEquals(target, fromShort.size)
        assertTrue(fromShort.all { it in 0.14f..1.0f })
        assertEquals(0.2f, fromShort.first(), 1e-3f)
        assertEquals(0.4f, fromShort.last(), 1e-3f)

        val exact = List(target) { i -> 0.2f + (i.toFloat() / target) * 0.7f }
        val fromExact = AudioRecorder.resampleWaveform(exact, target)
        assertEquals(target, fromExact.size)
        assertEquals(exact.first(), fromExact.first(), 1e-4f)

        val longSamples = List(120) { i -> if (i % 10 == 0) 0.95f else 0.25f }
        val fromLong = AudioRecorder.resampleWaveform(longSamples, target)
        assertEquals(target, fromLong.size)
        assertTrue(fromLong.all { it in 0.14f..1.0f })
    }
}
