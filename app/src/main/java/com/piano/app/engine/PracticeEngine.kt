package com.piano.app.engine

import com.piano.app.data.InputMode
import com.piano.app.data.Lesson
import com.piano.app.data.LessonNote
import com.piano.app.data.LessonSummary
import com.piano.app.data.NoteStatus
import com.piano.app.data.NoteUtils
import com.piano.app.data.PracticeMode
import com.piano.app.data.PracticeStep
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.roundToInt

data class PracticeUiState(
    val lesson: Lesson,
    val currentBeat: Float = 0f,
    val currentStepIndex: Int = 0,
    val totalSteps: Int = 0,
    val noteStatuses: Map<Int, NoteStatus> = emptyMap(),
    val hitMidisInCurrentStep: Set<Int> = emptySet(),
    val targetMidis: Set<Int> = emptySet(),
    val targetFingers: Map<Int, Int> = emptyMap(),
    val activeChordName: String? = null,
    val wrongFlashMidis: Set<Int> = emptySet(),
    val hitFlashMidis: Set<Int> = emptySet(),
    val score: Int = 0,
    val combo: Int = 0,
    val maxCombo: Int = 0,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val feedbackText: String = "",
    val feedbackIsPositive: Boolean? = null,
    val isPlayingDemo: Boolean = false,
    val isPaused: Boolean = false,
    val isFinished: Boolean = false,
    val tempoMultiplier: Float = 1.0f,
    val summary: LessonSummary? = null
) {
    val accuracy: Int
        get() {
            val attempts = correctCount + wrongCount
            return if (attempts == 0) 100 else ((correctCount * 100f) / attempts).roundToInt()
        }

    val progressFraction: Float
        get() = if (totalSteps == 0) 0f else (currentStepIndex.toFloat() / totalSteps).coerceIn(0f, 1f)
}

/**
 * Core evaluation engine for both Wait-for-Note and Rhythm practice modes.
 * Kept free of Android framework dependencies so it can be thoroughly unit tested.
 */
class PracticeEngine(
    private val lesson: Lesson,
    private val onSummaryReady: ((LessonSummary) -> Unit)? = null
) {
    val steps: List<PracticeStep> = lesson.notes
        .groupBy { (it.startBeat * 100f).roundToInt() }
        .toSortedMap()
        .values
        .map { group ->
            val sorted = group.sortedBy { it.midi }
            val chordLabel = sorted.firstOrNull { !it.label.isNullOrBlank() }?.label
                ?: NoteUtils.detectChordName(sorted.map { it.midi }.toSet())
            PracticeStep(
                startBeat = sorted.first().startBeat,
                notes = sorted,
                chordName = chordLabel
            )
        }

    private val _state = MutableStateFlow(initialState())
    val state: StateFlow<PracticeUiState> = _state.asStateFlow()

    private var lastWrongTimeMs = 0L
    private var lastHitTimeMs = 0L

    private fun initialState(): PracticeUiState {
        val statuses = lesson.notes.associate { it.id to NoteStatus.UPCOMING }.toMutableMap()
        val firstStep = steps.firstOrNull()
        firstStep?.notes?.forEach { statuses[it.id] = NoteStatus.ACTIVE }
        val targets = firstStep?.notes?.map { it.midi }?.toSet() ?: emptySet()
        val fingers = firstStep?.notes?.associate { it.midi to it.finger } ?: emptyMap()
        val hint = if (firstStep != null) buildTargetHint(firstStep) else ""

        return PracticeUiState(
            lesson = lesson,
            currentBeat = 0f,
            currentStepIndex = 0,
            totalSteps = steps.size,
            noteStatuses = statuses,
            targetMidis = targets,
            targetFingers = fingers,
            activeChordName = firstStep?.chordName,
            feedbackText = hint,
            feedbackIsPositive = null
        )
    }

    fun reset() {
        _state.value = initialState()
    }

    fun setTempoMultiplier(multiplier: Float) {
        _state.value = _state.value.copy(tempoMultiplier = multiplier.coerceIn(0.5f, 1.5f))
    }

    fun setPaused(paused: Boolean) {
        _state.value = _state.value.copy(isPaused = paused)
    }

    fun setPlayingDemo(playing: Boolean) {
        _state.value = _state.value.copy(
            isPlayingDemo = playing,
            feedbackText = if (playing) "Ouvindo demonstração..." else currentTargetHint()
        )
    }

    fun updateDemoBeat(beat: Float) {
        if (!_state.value.isPlayingDemo) return
        val clamped = beat.coerceIn(0f, lesson.totalBeats + 0.5f)
        val activeIds = lesson.notes.filter {
            clamped >= it.startBeat && clamped < it.startBeat + it.durationBeats
        }
        val activeMidis = activeIds.map { it.midi }.toSet()
        val fingers = activeIds.associate { it.midi to it.finger }
        _state.value = _state.value.copy(
            currentBeat = clamped,
            targetMidis = activeMidis,
            targetFingers = fingers
        )
    }

    /**
     * Advances the musical clock by [deltaSeconds].
     * Returns the current beat when a new integer beat was crossed (for metronome click), or null.
     */
    fun tick(deltaSeconds: Float, mode: PracticeMode): Int? {
        val current = _state.value
        if (current.isFinished || current.isPaused || current.isPlayingDemo) return null

        val beatsPerSecond = (lesson.bpm * current.tempoMultiplier) / 60f
        val deltaBeats = deltaSeconds * beatsPerSecond
        val previousBeatInt = kotlin.math.floor(current.currentBeat).toInt()

        // Clear short hit/wrong highlights smoothly
        val now = System.currentTimeMillis()
        val wrongFlash = if (current.wrongFlashMidis.isNotEmpty() && now - lastWrongTimeMs > 320L) {
            emptySet()
        } else {
            current.wrongFlashMidis
        }
        val hitFlash = if (current.hitFlashMidis.isNotEmpty() && now - lastHitTimeMs > 300L) {
            emptySet()
        } else {
            current.hitFlashMidis
        }

        if (mode == PracticeMode.WAIT_FOR_NOTE) {
            val step = steps.getOrNull(current.currentStepIndex) ?: return null
            // Smoothly approach the current step's beat and pause there
            val nextBeat = if (current.currentBeat < step.startBeat) {
                (current.currentBeat + deltaBeats).coerceAtMost(step.startBeat)
            } else {
                step.startBeat
            }
            if (nextBeat != current.currentBeat ||
                wrongFlash !== current.wrongFlashMidis ||
                hitFlash !== current.hitFlashMidis
            ) {
                _state.value = current.copy(
                    currentBeat = nextBeat,
                    wrongFlashMidis = wrongFlash,
                    hitFlashMidis = hitFlash
                )
            }
            val newBeatInt = kotlin.math.floor(nextBeat).toInt()
            return if (newBeatInt > previousBeatInt) newBeatInt else null
        }

        // RHYTHM mode: continuous scrolling with miss detection
        val nextBeat = current.currentBeat + deltaBeats
        var stepIdx = current.currentStepIndex
        var statuses = current.noteStatuses
        var wrongCount = current.wrongCount
        var combo = current.combo
        var feedback = current.feedbackText
        var positive = current.feedbackIsPositive

        val missWindowBeats = 0.85f
        while (stepIdx < steps.size && nextBeat > steps[stepIdx].startBeat + missWindowBeats) {
            val missedStep = steps[stepIdx]
            val mutable = statuses.toMutableMap()
            var anyMissed = false
            missedStep.notes.forEach { n ->
                if (mutable[n.id] != NoteStatus.HIT) {
                    mutable[n.id] = NoteStatus.MISSED
                    wrongCount++
                    anyMissed = true
                }
            }
            statuses = mutable
            if (anyMissed) {
                combo = 0
                feedback = "Ops! Acompanhe o ritmo."
                positive = false
            }
            stepIdx++
        }

        if (stepIdx >= steps.size && nextBeat >= lesson.totalBeats) {
            val summary = buildSummary(current.copy(wrongCount = wrongCount, combo = combo))
            _state.value = current.copy(
                currentBeat = lesson.totalBeats,
                currentStepIndex = steps.size,
                noteStatuses = statuses,
                targetMidis = emptySet(),
                wrongCount = wrongCount,
                combo = combo,
                wrongFlashMidis = wrongFlash,
                hitFlashMidis = hitFlash,
                isFinished = true,
                feedbackText = "Lição concluída!",
                feedbackIsPositive = true,
                summary = summary
            )
            onSummaryReady?.invoke(summary)
            return null
        }

        val activeStep = steps.getOrNull(stepIdx)
        val mutableStatuses = statuses.toMutableMap()
        if (stepIdx != current.currentStepIndex) {
            activeStep?.notes?.forEach {
                if (mutableStatuses[it.id] == NoteStatus.UPCOMING) {
                    mutableStatuses[it.id] = NoteStatus.ACTIVE
                }
            }
        }

        _state.value = current.copy(
            currentBeat = nextBeat,
            currentStepIndex = stepIdx,
            noteStatuses = mutableStatuses,
            hitMidisInCurrentStep = if (stepIdx != current.currentStepIndex) emptySet() else current.hitMidisInCurrentStep,
            targetMidis = activeStep?.notes?.map { it.midi }?.toSet() ?: emptySet(),
            targetFingers = activeStep?.notes?.associate { it.midi to it.finger } ?: emptyMap(),
            activeChordName = activeStep?.chordName,
            wrongCount = wrongCount,
            combo = combo,
            wrongFlashMidis = wrongFlash,
            hitFlashMidis = hitFlash,
            feedbackText = if (stepIdx != current.currentStepIndex && activeStep != null) {
                buildTargetHint(activeStep)
            } else {
                feedback
            },
            feedbackIsPositive = if (stepIdx != current.currentStepIndex) null else positive
        )

        val newBeatInt = kotlin.math.floor(nextBeat).toInt()
        return if (newBeatInt > previousBeatInt) newBeatInt else null
    }

    /**
     * Evaluates a user-played note coming from Touch, MIDI, or Microphone.
     */
    fun onNotePlayed(
        midi: Int,
        inputMode: InputMode = InputMode.TOUCH,
        practiceMode: PracticeMode = PracticeMode.WAIT_FOR_NOTE
    ): Boolean {
        val current = _state.value
        if (current.isFinished || current.isPaused || current.isPlayingDemo) return false

        val step = steps.getOrNull(current.currentStepIndex) ?: return false
        val targetMidis = step.notes.map { it.midi }.toSet()

        // Allow octave-tolerant pitch class matching when microphone detects harmonics
        val matchedMidi = when {
            midi in targetMidis -> midi
            inputMode == InputMode.MICROPHONE -> targetMidis.firstOrNull {
                NoteUtils.pitchClass(it) == NoteUtils.pitchClass(midi) && abs(it - midi) <= 12
            }
            else -> null
        }

        val now = System.currentTimeMillis()
        if (matchedMidi != null && matchedMidi !in current.hitMidisInCurrentStep) {
            val newHitSet = current.hitMidisInCurrentStep + matchedMidi
            val newCorrect = current.correctCount + 1
            val newCombo = current.combo + 1
            val newMaxCombo = maxOf(current.maxCombo, newCombo)
            val bonus = (newCombo.coerceAtMost(10)) * 10
            val newScore = current.score + 100 + bonus
            val mutableStatuses = current.noteStatuses.toMutableMap()
            step.notes.filter { it.midi == matchedMidi }.forEach {
                mutableStatuses[it.id] = NoteStatus.HIT
            }
            lastHitTimeMs = now

            val stepComplete = newHitSet.containsAll(targetMidis)
            if (stepComplete) {
                val nextIdx = current.currentStepIndex + 1
                if (nextIdx >= steps.size) {
                    val finishedState = current.copy(
                        currentBeat = lesson.totalBeats,
                        currentStepIndex = steps.size,
                        noteStatuses = mutableStatuses,
                        hitMidisInCurrentStep = emptySet(),
                        targetMidis = emptySet(),
                        targetFingers = emptyMap(),
                        hitFlashMidis = setOf(matchedMidi),
                        score = newScore,
                        combo = newCombo,
                        maxCombo = newMaxCombo,
                        correctCount = newCorrect,
                        isFinished = true,
                        feedbackText = "Excelente! Lição concluída!",
                        feedbackIsPositive = true
                    )
                    val summary = buildSummary(finishedState)
                    _state.value = finishedState.copy(summary = summary)
                    onSummaryReady?.invoke(summary)
                } else {
                    val nextStep = steps[nextIdx]
                    nextStep.notes.forEach {
                        if (mutableStatuses[it.id] == NoteStatus.UPCOMING) {
                            mutableStatuses[it.id] = NoteStatus.ACTIVE
                        }
                    }
                    val praise = if (newCombo >= 5) "Incrível! ${newCombo}x seguidas" else "Perfeito!"
                    _state.value = current.copy(
                        currentBeat = if (practiceMode == PracticeMode.WAIT_FOR_NOTE) {
                            step.startBeat
                        } else {
                            current.currentBeat
                        },
                        currentStepIndex = nextIdx,
                        noteStatuses = mutableStatuses,
                        hitMidisInCurrentStep = emptySet(),
                        targetMidis = nextStep.notes.map { it.midi }.toSet(),
                        targetFingers = nextStep.notes.associate { it.midi to it.finger },
                        activeChordName = nextStep.chordName,
                        hitFlashMidis = setOf(matchedMidi),
                        score = newScore,
                        combo = newCombo,
                        maxCombo = newMaxCombo,
                        correctCount = newCorrect,
                        feedbackText = "$praise • ${buildTargetHint(nextStep)}",
                        feedbackIsPositive = true
                    )
                }
            } else {
                val remaining = targetMidis - newHitSet
                val nextLabel = remaining.joinToString(" + ") { NoteUtils.noteName(it) }
                _state.value = current.copy(
                    noteStatuses = mutableStatuses,
                    hitMidisInCurrentStep = newHitSet,
                    hitFlashMidis = current.hitFlashMidis + matchedMidi,
                    score = newScore,
                    combo = newCombo,
                    maxCombo = newMaxCombo,
                    correctCount = newCorrect,
                    feedbackText = "Boa! Agora complete com: $nextLabel",
                    feedbackIsPositive = true
                )
            }
            return true
        }

        // Wrong note played
        if (matchedMidi == null) {
            lastWrongTimeMs = now
            val playedName = NoteUtils.noteName(midi)
            val expectedName = targetMidis.joinToString(" + ") { NoteUtils.noteName(it) }
            _state.value = current.copy(
                wrongCount = current.wrongCount + 1,
                combo = 0,
                wrongFlashMidis = setOf(midi),
                feedbackText = "Você tocou $playedName — tente $expectedName",
                feedbackIsPositive = false
            )
        }
        return false
    }

    private fun currentTargetHint(): String {
        val step = steps.getOrNull(_state.value.currentStepIndex) ?: return ""
        return buildTargetHint(step)
    }

    private fun buildTargetHint(step: PracticeStep): String {
        return if (step.notes.size > 1) {
            val label = step.chordName?.let { "Acorde $it: " } ?: "Toque juntas: "
            val names = step.notes.joinToString(" + ") { NoteUtils.noteName(it.midi) }
            "$label$names"
        } else {
            val note = step.notes.first()
            val name = NoteUtils.fullDisplayLabel(note.midi)
            "Toque $name • Dedo ${note.finger}"
        }
    }

    private fun buildSummary(state: PracticeUiState): LessonSummary {
        val accuracy = state.accuracy
        val stars = when {
            accuracy >= 95 -> 3
            accuracy >= 80 -> 2
            accuracy >= 60 -> 1
            else -> 1
        }
        return LessonSummary(
            lessonId = lesson.id,
            score = state.score,
            accuracy = accuracy,
            stars = stars,
            correctCount = state.correctCount,
            wrongCount = state.wrongCount,
            maxCombo = state.maxCombo
        )
    }
}
