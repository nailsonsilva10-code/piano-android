package com.piano.app.data

enum class Hand {
    RIGHT,
    LEFT
}

enum class Clef {
    TREBLE,
    BASS,
    GRAND
}

enum class VisualMode(val label: String) {
    SHEET_MUSIC("Partitura"),
    FALLING_NOTES("Notas Caindo")
}

enum class PracticeMode(val label: String) {
    WAIT_FOR_NOTE("Esperar"),
    RHYTHM("Ritmo")
}

enum class InputMode(val label: String) {
    TOUCH("Teclado na Tela"),
    MICROPHONE("Microfone"),
    MIDI("Teclado MIDI")
}

enum class NotationStyle(val label: String) {
    SOLFEGE("Dó Ré Mi"),
    LETTER("C D E"),
    NONE("Oculto")
}

enum class InstrumentVoice(val label: String) {
    ACOUSTIC_PIANO("Piano Clássico"),
    ELECTRIC_PIANO("Piano Elétrico"),
    SOFT_ORGAN("Órgão Suave")
}

enum class NoteStatus {
    UPCOMING,
    ACTIVE,
    HIT,
    MISSED
}

data class LessonNote(
    val id: Int,
    val midi: Int,
    val startBeat: Float,
    val durationBeats: Float,
    val hand: Hand = Hand.RIGHT,
    val finger: Int = 1,
    val label: String? = null
)

data class Lesson(
    val id: String,
    val moduleId: String,
    val order: Int,
    val title: String,
    val subtitle: String,
    val tip: String,
    val bpm: Int,
    val beatsPerMeasure: Int = 4,
    val clef: Clef = Clef.TREBLE,
    val difficultyLabel: String,
    val notes: List<LessonNote>
) {
    val totalBeats: Float
        get() = notes.maxOfOrNull { it.startBeat + it.durationBeats } ?: 4f

    val minMidi: Int
        get() = notes.minOfOrNull { it.midi } ?: 60

    val maxMidi: Int
        get() = notes.maxOfOrNull { it.midi } ?: 72

    val hasChords: Boolean
        get() = notes.groupBy { (it.startBeat * 100f).toInt() }.any { it.value.size > 1 }
}

data class LessonModule(
    val id: String,
    val number: Int,
    val title: String,
    val description: String,
    val lessons: List<Lesson>
)

data class LessonProgress(
    val lessonId: String,
    val bestStars: Int = 0,
    val bestAccuracy: Int = 0,
    val bestScore: Int = 0,
    val completedCount: Int = 0
)

data class PitchReading(
    val frequencyHz: Float,
    val midi: Int,
    val centsOffset: Float,
    val confidence: Float,
    val rmsDb: Float
)

data class PracticeStep(
    val startBeat: Float,
    val notes: List<LessonNote>,
    val chordName: String? = null
)

data class LessonSummary(
    val lessonId: String,
    val score: Int,
    val accuracy: Int,
    val stars: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val maxCombo: Int
)
