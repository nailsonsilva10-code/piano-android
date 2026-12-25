package com.piano.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.piano.app.data.InputMode
import com.piano.app.data.NoteUtils
import com.piano.app.data.PitchReading
import com.piano.app.ui.theme.PianoColors
import kotlin.math.abs

@Composable
fun InputStatusBar(
    inputMode: InputMode,
    pitchReading: PitchReading?,
    midiDeviceName: String?,
    feedbackText: String,
    feedbackIsPositive: Boolean?,
    modifier: Modifier = Modifier
) {
    val accent = when (feedbackIsPositive) {
        true -> PianoColors.HitGreen
        false -> PianoColors.WrongRed
        null -> PianoColors.RightHand
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(PianoColors.Surface)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: prompt or real-time feedback
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = feedbackText,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (feedbackIsPositive == false) PianoColors.WrongRed else PianoColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Right: active input badge + live mic pitch if listening
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(PianoColors.SurfaceElevated)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            val icon = when (inputMode) {
                InputMode.MICROPHONE -> Icons.Rounded.Mic
                InputMode.MIDI -> Icons.Rounded.Piano
                InputMode.TOUCH -> Icons.Rounded.TouchApp
            }
            val iconTint = when {
                inputMode == InputMode.MICROPHONE && pitchReading != null -> PianoColors.HitGreen
                inputMode == InputMode.MIDI && midiDeviceName != null -> PianoColors.HitGreen
                else -> PianoColors.TextSecondary
            }
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))

            val labelText = when (inputMode) {
                InputMode.MICROPHONE -> {
                    if (pitchReading != null) {
                        val name = NoteUtils.noteName(pitchReading.midi, includeOctave = true)
                        val tuned = if (abs(pitchReading.centsOffset) < 15f) "✓" else ""
                        "$name $tuned".trim()
                    } else {
                        "Ouvindo..."
                    }
                }
                InputMode.MIDI -> midiDeviceName?.take(14) ?: "Sem MIDI"
                InputMode.TOUCH -> "Toque"
            }
            Text(
                text = labelText,
                style = MaterialTheme.typography.labelMedium,
                color = iconTint,
                maxLines = 1
            )

            if (inputMode == InputMode.MICROPHONE && pitchReading != null) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(14.dp)
                        .clip(CircleShape)
                        .background(
                            if (abs(pitchReading.centsOffset) < 15f) PianoColors.HitGreen
                            else PianoColors.Gold
                        )
                )
            }
        }
    }
}
