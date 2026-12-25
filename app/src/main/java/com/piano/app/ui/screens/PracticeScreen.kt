package com.piano.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.piano.app.audio.MicPitchDetector
import com.piano.app.audio.MidiInputManager
import com.piano.app.audio.PianoSynthesizer
import com.piano.app.data.Hand
import com.piano.app.data.InputMode
import com.piano.app.data.Lesson
import com.piano.app.data.LessonCatalog
import com.piano.app.data.LessonSummary
import com.piano.app.data.NotationStyle
import com.piano.app.data.NoteUtils
import com.piano.app.data.PracticeMode
import com.piano.app.data.VisualMode
import com.piano.app.engine.PracticeEngine
import com.piano.app.ui.components.FallingNotesView
import com.piano.app.ui.components.InputStatusBar
import com.piano.app.ui.components.PianoKeyboard
import com.piano.app.ui.components.SheetMusicView
import com.piano.app.ui.theme.PianoColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PracticeScreen(
    lesson: Lesson,
    visualMode: VisualMode,
    practiceMode: PracticeMode,
    inputMode: InputMode,
    notationStyle: NotationStyle,
    metronomeEnabled: Boolean,
    synthesizer: PianoSynthesizer,
    micDetector: MicPitchDetector,
    midiManager: MidiInputManager,
    onVisualModeChange: (VisualMode) -> Unit,
    onPracticeModeChange: (PracticeMode) -> Unit,
    onInputModeChange: (InputMode) -> Unit,
    onNotationStyleChange: (NotationStyle) -> Unit,
    onMetronomeToggle: (Boolean) -> Unit,
    onLessonFinished: (LessonSummary) -> Unit,
    onOpenLesson: (Lesson) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val engine = remember(lesson.id) {
        PracticeEngine(lesson = lesson, onSummaryReady = onLessonFinished)
    }
    val state by engine.state.collectAsState()
    val pitchReading by micDetector.currentPitch.collectAsState()
    val midiDeviceName by midiManager.connectedDeviceName.collectAsState()
    val midiActiveNotes by midiManager.activeMidiNotes.collectAsState()

    val midiRange = remember(lesson.id) {
        NoteUtils.recommendedKeyboardRange(lesson.minMidi, lesson.maxMidi)
    }

    var touchPressedMidis by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var demoJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()

    val targetHands = remember(state.currentStepIndex, state.isPlayingDemo, lesson.id) {
        val active = if (state.isPlayingDemo) {
            lesson.notes.filter {
                state.currentBeat >= it.startBeat && state.currentBeat < it.startBeat + it.durationBeats
            }
        } else {
            engine.steps.getOrNull(state.currentStepIndex)?.notes.orEmpty()
        }
        active.associate { it.midi to it.hand }
    }

    fun stopDemo() {
        demoJob?.cancel()
        demoJob = null
        engine.setPlayingDemo(false)
        synthesizer.releaseAll()
    }

    fun toggleDemo() {
        if (state.isPlayingDemo) {
            stopDemo()
            return
        }
        engine.setPlayingDemo(true)
        demoJob = scope.launch {
            val msPerBeat = (60_000f / (lesson.bpm * state.tempoMultiplier)).toLong().coerceAtLeast(180L)
            val startTimeMs = System.currentTimeMillis()
            val ordered = lesson.notes.sortedBy { it.startBeat }
            val triggered = mutableSetOf<Int>()
            val released = mutableSetOf<Int>()
            val endBeat = lesson.totalBeats + 0.5f

            while (true) {
                val elapsedMs = System.currentTimeMillis() - startTimeMs
                val beat = elapsedMs.toFloat() / msPerBeat.toFloat()
                engine.updateDemoBeat(beat)

                ordered.forEach { note ->
                    if (note.id !in triggered && beat >= note.startBeat) {
                        triggered.add(note.id)
                        synthesizer.noteOn(note.midi, 0.78f)
                    }
                    if (note.id !in released && beat >= note.startBeat + note.durationBeats * 0.88f) {
                        released.add(note.id)
                        synthesizer.noteOff(note.midi)
                    }
                }

                if (beat >= endBeat) break
                delay(16L)
            }
            synthesizer.releaseAll()
            engine.setPlayingDemo(false)
        }
    }

    // Stop demo when leaving screen or switching lesson
    DisposableEffect(lesson.id) {
        onDispose {
            demoJob?.cancel()
            synthesizer.releaseAll()
        }
    }

    // Frame-synced clock loop
    LaunchedEffect(lesson.id, practiceMode, metronomeEnabled) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val deltaSec = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
                    val crossedBeat = engine.tick(deltaSec, practiceMode)
                    if (crossedBeat != null && metronomeEnabled && practiceMode == PracticeMode.RHYTHM) {
                        synthesizer.playMetronomeClick(accent = crossedBeat % lesson.beatsPerMeasure == 0)
                    }
                }
                lastNanos = nanos
            }
        }
    }

    // Collect MIDI note events
    LaunchedEffect(engine, practiceMode, inputMode) {
        midiManager.noteEvents.collect { event ->
            if (event.isNoteOn) {
                synthesizer.noteOn(event.midi, (event.velocity / 127f).coerceIn(0.2f, 1f))
                engine.onNotePlayed(event.midi, InputMode.MIDI, practiceMode)
            } else {
                synthesizer.noteOff(event.midi)
            }
        }
    }

    // Collect Microphone pitch note events
    LaunchedEffect(engine, practiceMode, inputMode) {
        micDetector.detectedNoteEvents.collect { midi ->
            if (inputMode == InputMode.MICROPHONE) {
                engine.onNotePlayed(midi, InputMode.MICROPHONE, practiceMode)
            }
        }
    }

    val pressedCombined = touchPressedMidis + midiActiveNotes
    val hasNextLesson = remember(lesson.id) { LessonCatalog.nextLessonAfter(lesson.id) != null }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PianoColors.Background)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // 1. Top Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                stopDemo()
                onBack()
            }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Voltar",
                    tint = PianoColors.TextPrimary
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lesson.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = PianoColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                LinearProgressIndicator(
                    progress = { state.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, end = 8.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(99.dp)),
                    color = PianoColors.RightHand,
                    trackColor = PianoColors.SurfaceElevated
                )
            }

            CompactStatPill("${state.score} pts", PianoColors.RightHand)
            Spacer(modifier = Modifier.width(6.dp))
            CompactStatPill("${state.accuracy}%", PianoColors.HitGreen)
            if (state.combo >= 2) {
                Spacer(modifier = Modifier.width(6.dp))
                CompactStatPill("${state.combo}x", PianoColors.Gold)
            }
        }

        // 2. Scrollable Controls Strip (Visual mode toggle, Practice mode, Demo, Tempo, Notation, Reset)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Dual-mode visual switcher (Sheet Music vs Falling Notes)
            ControlPill(
                icon = Icons.Rounded.MusicNote,
                label = "Partitura",
                active = visualMode == VisualMode.SHEET_MUSIC,
                activeColor = PianoColors.RightHand,
                onClick = { onVisualModeChange(VisualMode.SHEET_MUSIC) }
            )
            ControlPill(
                icon = Icons.Rounded.ViewStream,
                label = "Notas Caindo",
                active = visualMode == VisualMode.FALLING_NOTES,
                activeColor = PianoColors.LeftHand,
                onClick = { onVisualModeChange(VisualMode.FALLING_NOTES) }
            )

            // Wait vs Rhythm toggle
            val nextPracticeMode = if (practiceMode == PracticeMode.WAIT_FOR_NOTE) {
                PracticeMode.RHYTHM
            } else {
                PracticeMode.WAIT_FOR_NOTE
            }
            ControlPill(
                icon = if (practiceMode == PracticeMode.WAIT_FOR_NOTE) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                label = "Modo: ${practiceMode.label}",
                active = practiceMode == PracticeMode.RHYTHM,
                activeColor = PianoColors.Gold,
                onClick = { onPracticeModeChange(nextPracticeMode) }
            )

            // Listen demo button
            ControlPill(
                icon = Icons.Rounded.Headphones,
                label = if (state.isPlayingDemo) "Parar exemplo" else "Ouvir exemplo",
                active = state.isPlayingDemo,
                activeColor = PianoColors.HitGreen,
                onClick = { toggleDemo() }
            )

            // Speed cycle
            val tempos = listOf(0.5f, 0.75f, 1.0f, 1.25f)
            val nextTempo = tempos[(tempos.indexOfFirst { it == state.tempoMultiplier }.takeIf { it >= 0 } ?: 2).let { (it + 1) % tempos.size }]
            ControlPill(
                icon = Icons.Rounded.Speed,
                label = "${(state.tempoMultiplier * 100).toInt()}%",
                active = state.tempoMultiplier != 1.0f,
                activeColor = PianoColors.RightHand,
                onClick = { engine.setTempoMultiplier(nextTempo) }
            )

            // Metronome
            ControlPill(
                icon = Icons.Rounded.GraphicEq,
                label = "Metrônomo",
                active = metronomeEnabled,
                activeColor = PianoColors.Gold,
                onClick = { onMetronomeToggle(!metronomeEnabled) }
            )

            // Input mode cycle
            val nextInput = when (inputMode) {
                InputMode.TOUCH -> InputMode.MICROPHONE
                InputMode.MICROPHONE -> InputMode.MIDI
                InputMode.MIDI -> InputMode.TOUCH
            }
            val inputIcon = when (inputMode) {
                InputMode.TOUCH -> Icons.Rounded.TouchApp
                InputMode.MICROPHONE -> Icons.Rounded.Mic
                InputMode.MIDI -> Icons.Rounded.Piano
            }
            ControlPill(
                icon = inputIcon,
                label = when (inputMode) {
                    InputMode.TOUCH -> "Entrada: Tela"
                    InputMode.MICROPHONE -> "Entrada: Mic"
                    InputMode.MIDI -> "Entrada: MIDI"
                },
                active = inputMode != InputMode.TOUCH,
                activeColor = PianoColors.HitGreen,
                onClick = { onInputModeChange(nextInput) }
            )

            // Notation cycle
            val nextNotation = when (notationStyle) {
                NotationStyle.SOLFEGE -> NotationStyle.LETTER
                NotationStyle.LETTER -> NotationStyle.NONE
                NotationStyle.NONE -> NotationStyle.SOLFEGE
            }
            ControlPill(
                icon = null,
                label = "Nomes: ${notationStyle.label}",
                active = false,
                activeColor = PianoColors.RightHand,
                onClick = { onNotationStyleChange(nextNotation) }
            )

            // Restart
            ControlPill(
                icon = Icons.Rounded.Replay,
                label = "Reiniciar",
                active = false,
                activeColor = PianoColors.RightHand,
                onClick = {
                    stopDemo()
                    engine.reset()
                }
            )
        }

        // 3. Visual Music Stage (Partitura OR Notas Caindo)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.1f)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, PianoColors.SurfaceBorder, RoundedCornerShape(16.dp))
        ) {
            if (visualMode == VisualMode.SHEET_MUSIC) {
                SheetMusicView(
                    lesson = lesson,
                    currentBeat = state.currentBeat,
                    noteStatuses = state.noteStatuses,
                    notationStyle = notationStyle
                )
            } else {
                FallingNotesView(
                    lesson = lesson,
                    midiRange = midiRange,
                    currentBeat = state.currentBeat,
                    noteStatuses = state.noteStatuses,
                    notationStyle = notationStyle
                )
            }

            // Tiny hand legend badge
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xBB0E121B))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (lesson.notes.any { it.hand == Hand.RIGHT }) {
                    HandLegendDot("Dir.", PianoColors.RightHand)
                }
                if (lesson.notes.any { it.hand == Hand.LEFT }) {
                    HandLegendDot("Esq.", PianoColors.LeftHand)
                }
            }
        }

        // 4. Live Prompt & Input Feedback Bar
        InputStatusBar(
            inputMode = inputMode,
            pitchReading = pitchReading,
            midiDeviceName = midiDeviceName,
            feedbackText = state.feedbackText.ifBlank { lesson.tip },
            feedbackIsPositive = state.feedbackIsPositive
        )

        // 5. Interactive Piano Keyboard aligned with Falling Notes
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.92f)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, PianoColors.SurfaceBorder, RoundedCornerShape(14.dp))
        ) {
            PianoKeyboard(
                midiRange = midiRange,
                pressedMidis = pressedCombined,
                targetMidis = state.targetMidis,
                targetHands = targetHands,
                targetFingers = state.targetFingers,
                hitMidis = state.hitFlashMidis,
                wrongMidis = state.wrongFlashMidis,
                notationStyle = notationStyle,
                onNoteDown = { midi ->
                    touchPressedMidis = touchPressedMidis + midi
                    synthesizer.noteOn(midi, 0.85f)
                    if (!state.isPlayingDemo) {
                        engine.onNotePlayed(midi, InputMode.TOUCH, practiceMode)
                    }
                },
                onNoteUp = { midi ->
                    touchPressedMidis = touchPressedMidis - midi
                    synthesizer.noteOff(midi)
                }
            )
        }
    }

    // Completion Dialog
    val summary = state.summary
    if (state.isFinished && summary != null) {
        LessonSummaryDialog(
            lessonTitle = lesson.title,
            summary = summary,
            hasNextLesson = hasNextLesson,
            onRetry = {
                stopDemo()
                engine.reset()
            },
            onNextLesson = {
                stopDemo()
                LessonCatalog.nextLessonAfter(lesson.id)?.let(onOpenLesson)
            },
            onBackHome = {
                stopDemo()
                onBack()
            }
        )
    }
}

@Composable
private fun CompactStatPill(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = color
        )
    }
}

@Composable
private fun ControlPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) activeColor.copy(alpha = 0.2f) else PianoColors.Surface)
            .border(
                width = 1.dp,
                color = if (active) activeColor else PianoColors.SurfaceBorder,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) activeColor else PianoColors.TextSecondary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) activeColor else PianoColors.TextPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun HandLegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = PianoColors.TextPrimary
        )
    }
}
