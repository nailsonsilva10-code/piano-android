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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import com.piano.app.data.Clef
import com.piano.app.data.Hand
import com.piano.app.data.Lesson
import com.piano.app.data.LessonNote
import com.piano.app.data.NotationStyle
import com.piano.app.data.NoteStatus
import com.piano.app.data.NoteUtils
import com.piano.app.ui.theme.PianoColors
import kotlin.math.ceil

/**
 * Scrolling traditional sheet music view supporting Treble, Bass, and Grand Staff.
 * Inspired by Simply Piano's glowing playhead and real-time color-coded feedback.
 */
@Composable
fun SheetMusicView(
    lesson: Lesson,
    currentBeat: Float,
    noteStatuses: Map<Int, NoteStatus>,
    notationStyle: NotationStyle,
    modifier: Modifier = Modifier
) {
    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }
    val clefPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            color = android.graphics.Color.rgb(203, 213, 225)
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
    }
    val timeSigPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            color = android.graphics.Color.rgb(148, 163, 184)
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
    }
    val chordPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            color = android.graphics.Color.rgb(251, 191, 36)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF141B29), Color(0xFF101622))
                )
            )
    ) {
        val w = size.width
        val h = size.height
        val isGrand = lesson.clef == Clef.GRAND

        val lineGap = if (isGrand) {
            (h / 18f).coerceIn(10f, 18f)
        } else {
            (h / 11f).coerceIn(13f, 24f)
        }

        val playheadX = w * 0.28f
        val beatSpacing = (w * 0.145f).coerceIn(68f, 128f)

        val trebleTopY = if (isGrand) h * 0.18f else (h - lineGap * 4f) / 2f
        val bassTopY = if (isGrand) h * 0.59f else (h - lineGap * 4f) / 2f

        // Subtle parchment-dark staff lane bands
        drawStaffLines(
            topY = trebleTopY,
            lineGap = lineGap,
            width = w,
            showTreble = lesson.clef != Clef.BASS,
            clefPaint = clefPaint,
            timeSigPaint = timeSigPaint,
            beatsPerMeasure = lesson.beatsPerMeasure,
            isGrandBassHalf = false
        )

        if (isGrand) {
            drawStaffLines(
                topY = bassTopY,
                lineGap = lineGap,
                width = w,
                showTreble = false,
                clefPaint = clefPaint,
                timeSigPaint = timeSigPaint,
                beatsPerMeasure = lesson.beatsPerMeasure,
                isGrandBassHalf = true
            )
            // Connecting vertical bar on left edge for Grand Staff
            drawLine(
                color = Color(0xFF475569),
                start = Offset(24f, trebleTopY),
                end = Offset(24f, bassTopY + lineGap * 4f),
                strokeWidth = 4f
            )
        }

        // Measure bar lines scrolling with music
        val totalMeasures = ceil(lesson.totalBeats / lesson.beatsPerMeasure).toInt() + 1
        for (m in 0..totalMeasures) {
            val beat = (m * lesson.beatsPerMeasure).toFloat()
            val x = playheadX + (beat - currentBeat) * beatSpacing
            if (x < 96f || x > w + 20f) continue

            val barTop = if (isGrand) trebleTopY else if (lesson.clef == Clef.BASS) bassTopY else trebleTopY
            val barBottom = if (isGrand) bassTopY + lineGap * 4f else barTop + lineGap * 4f
            drawLine(
                color = Color(0xFF334155),
                start = Offset(x, barTop),
                end = Offset(x, barBottom),
                strokeWidth = if (m == totalMeasures - 1) 4f else 2f
            )
        }

        // Playhead glow zone
        val zoneTop = if (isGrand) trebleTopY - lineGap * 1.4f else trebleTopY - lineGap * 2f
        val zoneBottom = if (isGrand) bassTopY + lineGap * 5.4f else trebleTopY + lineGap * 6f
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    PianoColors.RightHand.copy(alpha = 0.22f),
                    Color.Transparent
                ),
                startX = playheadX - 38f,
                endX = playheadX + 38f
            ),
            topLeft = Offset(playheadX - 38f, zoneTop),
            size = Size(76f, zoneBottom - zoneTop),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawLine(
            color = PianoColors.RightHand.copy(alpha = 0.85f),
            start = Offset(playheadX, zoneTop),
            end = Offset(playheadX, zoneBottom),
            strokeWidth = 3.5f,
            cap = StrokeCap.Round
        )

        // Draw chord labels once per beat group
        val chordGroups = lesson.notes
            .filter { !it.label.isNullOrBlank() }
            .groupBy { (it.startBeat * 100f).toInt() }
        chordGroups.values.forEach { group ->
            val first = group.first()
            val x = playheadX + (first.startBeat - currentBeat) * beatSpacing
            if (x in 80f..(w + 60f)) {
                chordPaint.textSize = (lineGap * 1.15f).coerceIn(14f, 22f)
                drawContext.canvas.nativeCanvas.drawText(
                    first.label ?: "",
                    x,
                    trebleTopY - lineGap * 0.9f,
                    chordPaint
                )
            }
        }

        // Draw every visible note
        lesson.notes.forEach { note ->
            val x = playheadX + (note.startBeat - currentBeat) * beatSpacing
            if (x < 68f || x > w + 70f) return@forEach

            val useBassStaff = when (lesson.clef) {
                Clef.BASS -> true
                Clef.GRAND -> note.hand == Hand.LEFT
                Clef.TREBLE -> false
            }

            val staffTopY = if (useBassStaff) bassTopY else trebleTopY
            val bottomLineDiatonic = if (useBassStaff) 18 else 30 // G2=18 (bass), E4=30 (treble)
            val noteDiatonic = NoteUtils.diatonicIndex(note.midi)
            val stepsFromBottom = noteDiatonic - bottomLineDiatonic
            val y = (staffTopY + lineGap * 4f) - stepsFromBottom * (lineGap / 2f)

            val status = noteStatuses[note.id] ?: NoteStatus.UPCOMING
            val noteColor = when (status) {
                NoteStatus.HIT -> PianoColors.HitGreen
                NoteStatus.MISSED -> PianoColors.WrongRed
                NoteStatus.ACTIVE -> if (note.hand == Hand.LEFT) PianoColors.LeftHand else PianoColors.RightHand
                NoteStatus.UPCOMING -> if (note.hand == Hand.LEFT) {
                    PianoColors.LeftHand.copy(alpha = 0.72f)
                } else {
                    Color(0xFFE2E8F0)
                }
            }

            drawLedgerLines(
                x = x,
                stepsFromBottom = stepsFromBottom,
                staffBottomY = staffTopY + lineGap * 4f,
                lineGap = lineGap,
                color = Color(0xFF64748B)
            )

            // Active pulse ring
            if (status == NoteStatus.ACTIVE) {
                drawCircle(
                    color = noteColor.copy(alpha = 0.28f),
                    radius = lineGap * 0.95f,
                    center = Offset(x, y)
                )
            }

            // Duration tail bar (subtle visual cue like flowkey/Simply Piano)
            if (note.durationBeats > 0.5f) {
                val tailLen = (note.durationBeats * beatSpacing - lineGap * 1.1f).coerceAtLeast(0f)
                if (tailLen > 4f) {
                    drawRoundRect(
                        color = noteColor.copy(alpha = if (status == NoteStatus.ACTIVE) 0.28f else 0.14f),
                        topLeft = Offset(x + lineGap * 0.45f, y - lineGap * 0.22f),
                        size = Size(tailLen, lineGap * 0.44f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                }
            }

            drawNoteGlyph(
                x = x,
                y = y,
                lineGap = lineGap,
                note = note,
                color = noteColor,
                stepsFromBottom = stepsFromBottom,
                labelPaint = labelPaint,
                notationStyle = notationStyle,
                isActive = status == NoteStatus.ACTIVE
            )
        }
    }
}

private fun DrawScope.drawStaffLines(
    topY: Float,
    lineGap: Float,
    width: Float,
    showTreble: Boolean,
    clefPaint: Paint,
    timeSigPaint: Paint,
    beatsPerMeasure: Int,
    isGrandBassHalf: Boolean
) {
    // 5 horizontal staff lines
    for (i in 0..4) {
        val y = topY + i * lineGap
        drawLine(
            color = Color(0xFF3E4C66),
            start = Offset(24f, y),
            end = Offset(width, y),
            strokeWidth = 2f
        )
    }

    // Clef badge pill on the left side for readability across all Android fonts
    drawRect(
        color = Color(0xFF141B29).copy(alpha = 0.92f),
        topLeft = Offset(0f, topY - lineGap * 1.2f),
        size = Size(92f, lineGap * 6.4f)
    )

    val useTrebleGlyph = showTreble && !isGrandBassHalf
    val clefSymbol = if (useTrebleGlyph) "𝄞" else "𝄢"
    clefPaint.textSize = if (useTrebleGlyph) lineGap * 4.4f else lineGap * 3.4f
    clefPaint.color = if (useTrebleGlyph) {
        android.graphics.Color.rgb(56, 189, 248)
    } else {
        android.graphics.Color.rgb(167, 139, 250)
    }
    val clefY = if (useTrebleGlyph) topY + lineGap * 3.45f else topY + lineGap * 2.6f
    drawContext.canvas.nativeCanvas.drawText(clefSymbol, 46f, clefY, clefPaint)

    // Time signature
    timeSigPaint.textSize = lineGap * 1.85f
    drawContext.canvas.nativeCanvas.drawText(
        beatsPerMeasure.toString(),
        78f,
        topY + lineGap * 1.65f,
        timeSigPaint
    )
    drawContext.canvas.nativeCanvas.drawText(
        "4",
        78f,
        topY + lineGap * 3.65f,
        timeSigPaint
    )
}

private fun DrawScope.drawLedgerLines(
    x: Float,
    stepsFromBottom: Int,
    staffBottomY: Float,
    lineGap: Float,
    color: Color
) {
    val halfWidth = lineGap * 0.9f
    if (stepsFromBottom <= -2) {
        var step = -2
        while (step >= stepsFromBottom) {
            val y = staffBottomY - step * (lineGap / 2f)
            drawLine(color, Offset(x - halfWidth, y), Offset(x + halfWidth, y), strokeWidth = 2.4f)
            step -= 2
        }
    } else if (stepsFromBottom >= 10) {
        var step = 10
        while (step <= stepsFromBottom) {
            val y = staffBottomY - step * (lineGap / 2f)
            drawLine(color, Offset(x - halfWidth, y), Offset(x + halfWidth, y), strokeWidth = 2.4f)
            step += 2
        }
    }
}

private fun DrawScope.drawNoteGlyph(
    x: Float,
    y: Float,
    lineGap: Float,
    note: LessonNote,
    color: Color,
    stepsFromBottom: Int,
    labelPaint: Paint,
    notationStyle: NotationStyle,
    isActive: Boolean
) {
    val headW = lineGap * 1.24f
    val headH = lineGap * 0.88f
    val isHollow = note.durationBeats >= 2f
    val isWhole = note.durationBeats >= 4f

    // Sharp accidental
    if (NoteUtils.isSharp(note.midi)) {
        labelPaint.textSize = (lineGap * 1.15f).coerceIn(13f, 22f)
        labelPaint.color = android.graphics.Color.rgb(241, 245, 249)
        drawContext.canvas.nativeCanvas.drawText("#", x - headW * 0.9f, y + lineGap * 0.35f, labelPaint)
    }

    // Stem (unless whole note)
    if (!isWhole) {
        val stemUp = stepsFromBottom < 4
        val stemX = if (stemUp) x + headW * 0.44f else x - headW * 0.44f
        val stemLength = lineGap * 3.1f
        val stemEndY = if (stemUp) y - stemLength else y + stemLength
        drawLine(
            color = color,
            start = Offset(stemX, y),
            end = Offset(stemX, stemEndY),
            strokeWidth = 3f,
            cap = StrokeCap.Round
        )

        // Eighth-note flag
        if (note.durationBeats <= 0.5f) {
            val flagDir = if (stemUp) 1f else -1f
            drawLine(
                color = color,
                start = Offset(stemX, stemEndY),
                end = Offset(stemX + lineGap * 0.72f, stemEndY + flagDir * lineGap * 0.9f),
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
            )
        }
    }

    // Notehead
    if (isHollow) {
        drawOval(
            color = Color(0xFF101622),
            topLeft = Offset(x - headW / 2f, y - headH / 2f),
            size = Size(headW, headH)
        )
        drawOval(
            color = color,
            topLeft = Offset(x - headW / 2f, y - headH / 2f),
            size = Size(headW, headH),
            style = Stroke(width = if (isActive) 4.2f else 3.2f)
        )
    } else {
        drawOval(
            color = color,
            topLeft = Offset(x - headW / 2f, y - headH / 2f),
            size = Size(headW, headH)
        )
    }

    // Optional note label right below the head
    if (notationStyle != NotationStyle.NONE) {
        val label = NoteUtils.noteName(note.midi, notationStyle)
        labelPaint.textSize = (lineGap * 0.72f).coerceIn(10f, 15f)
        labelPaint.color = if (isActive) {
            android.graphics.Color.rgb(255, 255, 255)
        } else {
            android.graphics.Color.rgb(203, 213, 225)
        }
        drawContext.canvas.nativeCanvas.drawText(
            label,
            x,
            y + headH * 0.5f + lineGap * 0.85f,
            labelPaint
        )
    }
}
