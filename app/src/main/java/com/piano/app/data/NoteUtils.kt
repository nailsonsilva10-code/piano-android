package com.piano.app.data

import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

object NoteUtils {
    private val solfegeNames = arrayOf(
        "Dó", "Dó#", "Ré", "Ré#", "Mi", "Fá",
        "Fá#", "Sol", "Sol#", "Lá", "Lá#", "Si"
    )

    private val letterNames = arrayOf(
        "C", "C#", "D", "D#", "E", "F",
        "F#", "G", "G#", "A", "A#", "B"
    )

    private val isBlackLookup = booleanArrayOf(
        false, true, false, true, false, false,
        true, false, true, false, true, false
    )

    private val diatonicStepLookup = intArrayOf(
        0, 0, 1, 1, 2, 3,
        3, 4, 4, 5, 5, 6
    )

    fun isBlackKey(midi: Int): Boolean {
        val pc = ((midi % 12) + 12) % 12
        return isBlackLookup[pc]
    }

    fun isSharp(midi: Int): Boolean = isBlackKey(midi)

    fun octave(midi: Int): Int = (midi / 12) - 1

    fun pitchClass(midi: Int): Int = ((midi % 12) + 12) % 12

    fun diatonicIndex(midi: Int): Int {
        val oct = octave(midi)
        val pc = pitchClass(midi)
        return oct * 7 + diatonicStepLookup[pc]
    }

    fun noteName(
        midi: Int,
        style: NotationStyle = NotationStyle.SOLFEGE,
        includeOctave: Boolean = false
    ): String {
        val pc = pitchClass(midi)
        val base = when (style) {
            NotationStyle.SOLFEGE -> solfegeNames[pc]
            NotationStyle.LETTER -> letterNames[pc]
            NotationStyle.NONE -> return ""
        }
        return if (includeOctave) "$base${octave(midi)}" else base
    }

    fun fullDisplayLabel(midi: Int): String {
        val solfege = noteName(midi, NotationStyle.SOLFEGE, includeOctave = false)
        val letter = noteName(midi, NotationStyle.LETTER, includeOctave = true)
        return "$solfege ($letter)"
    }

    fun midiToFrequency(midi: Int): Double {
        return 440.0 * 2.0.pow((midi - 69) / 12.0)
    }

    fun frequencyToMidiAndCents(frequencyHz: Float): Pair<Int, Float> {
        if (frequencyHz <= 0f) return 60 to 0f
        val exactMidi = 69.0 + 12.0 * (ln(frequencyHz / 440.0) / ln(2.0))
        val nearest = exactMidi.roundToInt()
        val cents = ((exactMidi - nearest) * 100.0).toFloat()
        return nearest to cents
    }

    /**
     * Identifies common triads/dyads played simultaneously for live feedback.
     */
    fun detectChordName(activeMidis: Set<Int>): String? {
        if (activeMidis.size < 2) return null
        val sortedPcs = activeMidis.map { pitchClass(it) }.distinct().sorted()
        if (sortedPcs.size < 3) return null

        for (root in sortedPcs) {
            val intervals = sortedPcs.map { (it - root + 12) % 12 }.toSet()
            val rootLetter = letterNames[root]
            val rootSolfege = solfegeNames[root]
            when {
                intervals.containsAll(listOf(0, 4, 7)) -> return "$rootLetter Maior ($rootSolfege)"
                intervals.containsAll(listOf(0, 3, 7)) -> return "${rootLetter}m ($rootSolfege menor)"
                intervals.containsAll(listOf(0, 3, 6)) -> return "${rootLetter}° ($rootSolfege dim)"
                intervals.containsAll(listOf(0, 4, 8)) -> return "${rootLetter}+ ($rootSolfege aum)"
                intervals.containsAll(listOf(0, 5, 7)) -> return "${rootLetter}sus4"
                intervals.containsAll(listOf(0, 2, 7)) -> return "${rootLetter}sus2"
            }
        }
        return null
    }

    /**
     * Returns a comfortable white-key keyboard range [startMidi, endMidi] covering a lesson.
     */
    fun recommendedKeyboardRange(minMidi: Int, maxMidi: Int): IntRange {
        val desiredStart = minOf(minMidi - 2, 60)
        val desiredEnd = maxOf(maxMidi + 2, desiredStart + 23)
        // Snap start to C or F and end to B or E so keyboard edges look natural
        val start = snapDownToNatural(desiredStart.coerceAtLeast(36))
        val end = snapUpToNatural(desiredEnd.coerceAtMost(84))
        // Ensure at least 2 full octaves (24 semitones)
        val adjustedEnd = if (end - start < 23) (start + 23).coerceAtMost(84) else end
        return start..adjustedEnd
    }

    fun snapDownToNatural(midi: Int): Int = if (isBlackKey(midi)) midi - 1 else midi

    fun snapUpToNatural(midi: Int): Int = if (isBlackKey(midi)) midi + 1 else midi

    /**
     * Counts white keys from startMidi (inclusive) to endMidi (inclusive).
     */
    fun whiteKeysInRange(range: IntRange): List<Int> = range.filter { !isBlackKey(it) }

    /**
     * Computes normalized horizontal bounds [left, right] in 0..1 for any key in [range].
     */
    fun keyHorizontalFraction(midi: Int, range: IntRange): Pair<Float, Float> {
        val whiteKeys = whiteKeysInRange(range)
        val totalWhite = whiteKeys.size.coerceAtLeast(1)
        val whiteWidth = 1f / totalWhite

        if (!isBlackKey(midi)) {
            val idx = whiteKeys.indexOf(midi).coerceAtLeast(0)
            val left = idx * whiteWidth
            return left to (left + whiteWidth)
        }

        // Black key sits straddling the boundary after its lower adjacent white key
        val leftWhiteIdx = whiteKeys.indexOf(midi - 1)
        if (leftWhiteIdx < 0) {
            return 0f to (whiteWidth * 0.6f)
        }
        val blackWidth = whiteWidth * 0.62f
        val boundary = (leftWhiteIdx + 1) * whiteWidth
        return (boundary - blackWidth / 2f) to (boundary + blackWidth / 2f)
    }

    fun fingerShortHint(finger: Int): String = when (finger) {
        1 -> "Polegar"
        2 -> "Indicador"
        3 -> "Médio"
        4 -> "Anelar"
        5 -> "Mindinho"
        else -> ""
    }
}
