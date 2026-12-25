package com.piano.app.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import com.piano.app.data.Hand
import com.piano.app.data.Lesson
import com.piano.app.data.NotationStyle
import com.piano.app.data.NoteStatus
import com.piano.app.data.NoteUtils
import com.piano.app.ui.theme.PianoColors

/**
 * Synthesia-style falling notes lane aligned precisely with the PianoKeyboard below.
 */
@Composable
fun FallingNotesView(
    lesson: Lesson,
    midiRange: IntRange,
    currentBeat: Float,
    noteStatuses: Map<Int, NoteStatus>,
    notationStyle: NotationStyle,
    modifier: Modifier = Modifier
) {
    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            color = android.graphics.Color.WHITE
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }

    val whiteKeys = remember(midiRange) { NoteUtils.whiteKeysInRange(midiRange) }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A0E17), Color(0xFF121A2A))
                )
            )
    ) {
        val w = size.width
        val h = size.height
        val hitLineY = h - 10f
        val visibleBeats = 4.2f
        val pixelsPerBeat = (hitLineY / visibleBeats).coerceAtLeast(36f)

        // Vertical key guide lanes aligned with white keys
        val totalWhite = whiteKeys.size.coerceAtLeast(1)
        val whiteWidth = w / totalWhite
        whiteKeys.forEachIndexed { idx, midi ->
            val x = idx * whiteWidth
            val isC = NoteUtils.pitchClass(midi) == 0
            drawLine(
                color = if (isC) Color(0xFF334155) else Color(0xFF1E293B).copy(alpha = 0.55f),
                start = Offset(x, 0f),
                end = Offset(x, hitLineY),
                strokeWidth = if (isC) 2.2f else 1f
            )
        }

        // Subtle horizontal beat grid lines
        val firstBeatLine = kotlin.math.floor(currentBeat).toInt()
        val lastBeatLine = firstBeatLine + 6
        for (b in firstBeatLine..lastBeatLine) {
            val y = hitLineY - (b - currentBeat) * pixelsPerBeat
            if (y in 0f..hitLineY) {
                val isMeasure = b % lesson.beatsPerMeasure == 0
                drawLine(
                    color = if (isMeasure) Color(0xFF334155) else Color(0xFF1E293B).copy(alpha = 0.45f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = if (isMeasure) 2f else 1f
                )
            }
        }

        // Glowing hit line at the bottom edge meeting the keyboard
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, PianoColors.RightHand.copy(alpha = 0.35f)),
                startY = hitLineY - 22f,
                endY = hitLineY
            ),
            topLeft = Offset(0f, hitLineY - 22f),
            size = Size(w, 22f)
        )
        drawLine(
            color = PianoColors.RightHand.copy(alpha = 0.85f),
            start = Offset(0f, hitLineY),
            end = Offset(w, hitLineY),
            strokeWidth = 3f
        )

        // Draw falling note bars
        lesson.notes.forEach { note ->
            val bottomY = hitLineY - (note.startBeat - currentBeat) * pixelsPerBeat
            val rawHeight = (note.durationBeats * pixelsPerBeat - 6f).coerceAtLeast(22f)
            val topY = bottomY - rawHeight

            // Skip notes outside viewport
            if (bottomY < -20f || topY > h + 20f) return@forEach

            val (leftFrac, rightFrac) = NoteUtils.keyHorizontalFraction(note.midi, midiRange)
            val isBlack = NoteUtils.isBlackKey(note.midi)
            val inset = if (isBlack) 1f else 3f
            val left = leftFrac * w + inset
            val barW = ((rightFrac - leftFrac) * w - inset * 2f).coerceAtLeast(8f)

            val status = noteStatuses[note.id] ?: NoteStatus.UPCOMING
            val baseColor = when (status) {
                NoteStatus.HIT -> PianoColors.HitGreen
                NoteStatus.MISSED -> PianoColors.WrongRed
                else -> if (note.hand == Hand.LEFT) PianoColors.LeftHand else PianoColors.RightHand
            }
            val topColor = when (status) {
                NoteStatus.ACTIVE -> baseColor.copy(alpha = 1f)
                NoteStatus.HIT -> Color(0xFF4ADE80)
                NoteStatus.MISSED -> baseColor.copy(alpha = 0.55f)
                NoteStatus.UPCOMING -> baseColor.copy(alpha = 0.82f)
            }
            val bottomColor = when (status) {
                NoteStatus.HIT -> Color(0xFF16A34A)
                NoteStatus.MISSED -> Color(0xFF991B1B)
                else -> if (note.hand == Hand.LEFT) PianoColors.LeftHandDark else PianoColors.RightHandDark
            }

            // Glow halo for active notes reaching the hit line
            if (status == NoteStatus.ACTIVE) {
                drawRoundRect(
                    color = baseColor.copy(alpha = 0.35f),
                    topLeft = Offset(left - 3f, topY - 3f),
                    size = Size(barW + 6f, rawHeight + 6f),
                    cornerRadius = CornerRadius(14f, 14f)
                )
            }

            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(topColor, bottomColor),
                    startY = topY,
                    endY = bottomY
                ),
                topLeft = Offset(left, topY),
                size = Size(barW, rawHeight),
                cornerRadius = CornerRadius(10f, 10f)
            )

            // Crisp border highlight
            drawRoundRect(
                color = if (status == NoteStatus.ACTIVE) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.25f),
                topLeft = Offset(left, topY),
                size = Size(barW, rawHeight),
                cornerRadius = CornerRadius(10f, 10f),
                style = Stroke(width = if (status == NoteStatus.ACTIVE) 2.5f else 1.2f)
            )

            // Label (note name + finger) inside the bar when tall enough
            if (rawHeight >= 26f && bottomY > 18f) {
                val textY = (bottomY - 9f).coerceAtMost(hitLineY - 8f)
                val noteLabel = if (notationStyle == NotationStyle.NONE) {
                    note.finger.toString()
                } else {
                    NoteUtils.noteName(note.midi, notationStyle)
                }
                labelPaint.textSize = (barW * 0.34f).coerceIn(10f, 17f)
                drawContext.canvas.nativeCanvas.drawText(
                    noteLabel,
                    left + barW / 2f,
                    textY,
                    labelPaint
                )
            }
        }
    }
}
