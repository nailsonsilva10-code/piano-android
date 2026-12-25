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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.piano.app.audio.MicPitchDetector
import com.piano.app.audio.MidiInputManager
import com.piano.app.audio.PianoSynthesizer
import com.piano.app.data.InputMode
import com.piano.app.data.InstrumentVoice
import com.piano.app.data.NotationStyle
import com.piano.app.data.NoteUtils
import com.piano.app.ui.components.PianoKeyboard
import com.piano.app.ui.theme.PianoColors

@Composable
fun FreePlayScreen(
    voice: InstrumentVoice,
    notationStyle: NotationStyle,
    inputMode: InputMode,
    synthesizer: PianoSynthesizer,
    micDetector: MicPitchDetector,
    midiManager: MidiInputManager,
    onVoiceChange: (InstrumentVoice) -> Unit,
    onNotationStyleChange: (NotationStyle) -> Unit,
    onInputModeChange: (InputMode) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var startOctave by remember { mutableIntStateOf(3) }
    var touchPressedMidis by remember { mutableStateOf<Set<Int>>(emptySet()) }

    val midiActiveNotes by midiManager.activeMidiNotes.collectAsState()
    val midiDeviceName by midiManager.connectedDeviceName.collectAsState()
    val pitchReading by micDetector.currentPitch.collectAsState()

    val startMidi = (startOctave + 1) * 12 // C3 = 48
    val midiRange = startMidi..(startMidi + 23) // 2 full octaves

    val activeMidis = touchPressedMidis + midiActiveNotes
    val chordName = NoteUtils.detectChordName(activeMidis)
    val noteReadout = when {
        chordName != null -> chordName
        activeMidis.isNotEmpty() -> activeMidis.sorted().joinToString(" • ") { NoteUtils.fullDisplayLabel(it) }
        inputMode == InputMode.MICROPHONE && pitchReading != null -> {
            "${NoteUtils.fullDisplayLabel(pitchReading!!.midi)} • ${pitchReading!!.frequencyHz.toInt()} Hz"
        }
        else -> "Toque nas teclas ou conecte um teclado MIDI"
    }

    LaunchedEffect(midiManager) {
        midiManager.noteEvents.collect { event ->
            if (event.isNoteOn) {
                synthesizer.noteOn(event.midi, (event.velocity / 127f).coerceIn(0.2f, 1f))
            } else {
                synthesizer.noteOff(event.midi)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PianoColors.Background)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Voltar",
                        tint = PianoColors.TextPrimary
                    )
                }
                Text(
                    text = "Piano Livre",
                    style = MaterialTheme.typography.headlineMedium,
                    color = PianoColors.TextPrimary
                )
            }

            // Octave shifter
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(PianoColors.Surface)
                    .border(1.dp, PianoColors.SurfaceBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 4.dp)
            ) {
                IconButton(
                    onClick = { if (startOctave > 1) startOctave-- },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Oitava abaixo", tint = PianoColors.TextPrimary)
                }
                Text(
                    text = "C$startOctave – B${startOctave + 1}",
                    style = MaterialTheme.typography.labelMedium,
                    color = PianoColors.RightHand
                )
                IconButton(
                    onClick = { if (startOctave < 5) startOctave++ },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Oitava acima", tint = PianoColors.TextPrimary)
                }
            }
        }

        // Voice, notation, and mic toggle controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            InstrumentVoice.entries.forEach { v ->
                val selected = v == voice
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) PianoColors.RightHand.copy(alpha = 0.2f) else PianoColors.Surface)
                        .border(
                            1.dp,
                            if (selected) PianoColors.RightHand else PianoColors.SurfaceBorder,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { onVoiceChange(v) }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = v.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) PianoColors.RightHand else PianoColors.TextPrimary
                    )
                }
            }

            val nextNotation = when (notationStyle) {
                NotationStyle.SOLFEGE -> NotationStyle.LETTER
                NotationStyle.LETTER -> NotationStyle.NONE
                NotationStyle.NONE -> NotationStyle.SOLFEGE
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(PianoColors.Surface)
                    .border(1.dp, PianoColors.SurfaceBorder, RoundedCornerShape(10.dp))
                    .clickable { onNotationStyleChange(nextNotation) }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "Nomes: ${notationStyle.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = PianoColors.TextPrimary
                )
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (inputMode == InputMode.MICROPHONE) PianoColors.HitGreen.copy(alpha = 0.18f)
                        else PianoColors.Surface
                    )
                    .border(
                        1.dp,
                        if (inputMode == InputMode.MICROPHONE) PianoColors.HitGreen else PianoColors.SurfaceBorder,
                        RoundedCornerShape(10.dp)
                    )
                    .clickable {
                        onInputModeChange(
                            if (inputMode == InputMode.MICROPHONE) InputMode.TOUCH else InputMode.MICROPHONE
                        )
                    }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = if (inputMode == InputMode.MICROPHONE) PianoColors.HitGreen else PianoColors.TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (inputMode == InputMode.MICROPHONE) "Afinador Mic ON" else "Afinador Mic",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (inputMode == InputMode.MICROPHONE) PianoColors.HitGreen else PianoColors.TextPrimary
                )
            }
        }

        // Note / Chord Live Display Banner
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(PianoColors.Surface)
                .border(1.dp, PianoColors.SurfaceBorder, RoundedCornerShape(18.dp))
                .padding(vertical = 18.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (chordName != null) "ACORDE DETECTADO" else "NOTA ATUAL",
                style = MaterialTheme.typography.labelSmall,
                color = if (chordName != null) PianoColors.Gold else PianoColors.TextMuted
            )
            Text(
                text = noteReadout,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = if (chordName != null) PianoColors.Gold else PianoColors.RightHand
            )
            if (midiDeviceName != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Piano,
                        contentDescription = null,
                        tint = PianoColors.HitGreen,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "MIDI: $midiDeviceName",
                        style = MaterialTheme.typography.labelSmall,
                        color = PianoColors.HitGreen
                    )
                }
            }
        }

        // Interactive Keyboard filling remaining space
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, PianoColors.SurfaceBorder, RoundedCornerShape(16.dp))
        ) {
            PianoKeyboard(
                midiRange = midiRange,
                pressedMidis = activeMidis,
                targetMidis = if (inputMode == InputMode.MICROPHONE && pitchReading != null) {
                    setOf(pitchReading!!.midi)
                } else {
                    emptySet()
                },
                notationStyle = notationStyle,
                onNoteDown = { midi ->
                    touchPressedMidis = touchPressedMidis + midi
                    synthesizer.noteOn(midi, 0.85f)
                },
                onNoteUp = { midi ->
                    touchPressedMidis = touchPressedMidis - midi
                    synthesizer.noteOff(midi)
                }
            )
        }
    }
}
