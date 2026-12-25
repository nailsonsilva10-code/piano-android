package com.piano.app

import com.piano.app.data.NotationStyle
import com.piano.app.data.NoteUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteUtilsTest {

    @Test
    fun `middle C maps to expected frequency, diatonic index, and names`() {
        assertEquals(60, 60)
        assertFalse(NoteUtils.isBlackKey(60))
        assertEquals(4, NoteUtils.octave(60))
        assertEquals(28, NoteUtils.diatonicIndex(60))
        assertEquals("Dó", NoteUtils.noteName(60, NotationStyle.SOLFEGE))
        assertEquals("C4", NoteUtils.noteName(60, NotationStyle.LETTER, includeOctave = true))
        assertEquals(261.63, NoteUtils.midiToFrequency(60), 0.05)
    }

    @Test
    fun `A4 frequency conversion round trips cleanly`() {
        assertEquals(440.0, NoteUtils.midiToFrequency(69), 0.001)
        val (midi, cents) = NoteUtils.frequencyToMidiAndCents(440f)
        assertEquals(69, midi)
        assertEquals(0f, cents, 0.5f)
    }

    @Test
    fun `chord detection identifies major and minor triads`() {
        assertEquals("C Maior (Dó)", NoteUtils.detectChordName(setOf(60, 64, 67)))
        assertEquals("Am (Lá menor)", NoteUtils.detectChordName(setOf(57, 60, 64)))
        assertEquals("G Maior (Sol)", NoteUtils.detectChordName(setOf(55, 59, 62)))
        assertEquals("F Maior (Fá)", NoteUtils.detectChordName(setOf(53, 57, 60)))
    }

    @Test
    fun `keyboard horizontal geometry keeps black keys centered over boundaries`() {
        val range = 60..71 // C4..B4 (7 white keys)
        val (cLeft, cRight) = NoteUtils.keyHorizontalFraction(60, range)
        val (dLeft, _) = NoteUtils.keyHorizontalFraction(62, range)
        val (csLeft, csRight) = NoteUtils.keyHorizontalFraction(61, range)

        assertEquals(0f, cLeft, 0.001f)
        assertEquals(cRight, dLeft, 0.001f)
        val csCenter = (csLeft + csRight) / 2f
        assertEquals(cRight, csCenter, 0.001f)
        assertTrue(csLeft > cLeft && csRight < 1f)
    }
}
