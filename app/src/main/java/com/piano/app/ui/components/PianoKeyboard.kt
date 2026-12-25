package com.piano.app.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import com.piano.app.data.Hand
import com.piano.app.data.NotationStyle
import com.piano.app.data.NoteUtils
import com.piano.app.ui.theme.PianoColors

/**
 * Interactive multi-touch piano keyboard rendered with Canvas.
 * Supports chord playing, target note highlighting by hand, finger hints, and hit/error flashes.
 */
@Composable
fun PianoKeyboard(
    midiRange: IntRange,
    pressedMidis: Set<Int>,
    targetMidis: Set<Int>,
    targetHands: Map<Int, Hand> = emptyMap(),
    targetFingers: Map<Int, Int> = emptyMap(),
    hitMidis: Set<Int> = emptySet(),
    wrongMidis: Set<Int> = emptySet(),
    notationStyle: NotationStyle = NotationStyle.SOLFEGE,
    onNoteDown: (Int) -> Unit,
    onNoteUp: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val whiteKeys = remember(midiRange) { NoteUtils.whiteKeysInRange(midiRange) }
    val blackKeys = remember(midiRange) { midiRange.filter { NoteUtils.isBlackKey(it) } }
    val activePointers = remember { mutableStateMapOf<PointerId, Int>() }

    val latestNoteDown by rememberUpdatedState(onNoteDown)
    val latestNoteUp by rememberUpdatedState(onNoteUp)

    val whiteLabelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }
    val fingerBadgePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            color = android.graphics.Color.WHITE
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }
    val blackLabelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            color = android.graphics.Color.argb(215, 226, 232, 240)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0D14))
            .pointerInput(midiRange) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)

                        event.changes.forEach { change ->
                            val id = change.id
                            if (change.pressed) {
                                val midi = hitTestKey(
                                    x = change.position.x,
                                    y = change.position.y,
                                    width = w,
                                    height = h,
                                    midiRange = midiRange,
                                    whiteKeys = whiteKeys,
                                    blackKeys = blackKeys
                                )
                                val prev = activePointers[id]
                                if (prev != midi) {
                                    if (prev != null) {
                                        activePointers.remove(id)
                                        if (!activePointers.values.contains(prev)) {
                                            latestNoteUp(prev)
                                        }
                                    }
                                    if (midi != null) {
                                        activePointers[id] = midi
                                        latestNoteDown(midi)
                                    }
                                }
                                change.consume()
                            } else {
                                val prev = activePointers.remove(id)
                                if (prev != null && !activePointers.values.contains(prev)) {
                                    latestNoteUp(prev)
                                }
                                change.consume()
                            }
                        }
                    }
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val totalWhite = whiteKeys.size.coerceAtLeast(1)
        val whiteWidth = w / totalWhite
        val blackHeight = h * 0.60f

        // 1. Top velvet red/dark piano rail
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF1F2937), Color(0xFF0B0F18))
            ),
            topLeft = Offset.Zero,
            size = Size(w, 6f)
        )

        // 2. White keys
        whiteKeys.forEachIndexed { idx, midi ->
            val left = idx * whiteWidth
            val isPressed = midi in pressedMidis
            val isTarget = midi in targetMidis
            val isHit = midi in hitMidis
            val isWrong = midi in wrongMidis
            val hand = targetHands[midi] ?: Hand.RIGHT
            val targetColor = if (hand == Hand.LEFT) PianoColors.LeftHand else PianoColors.RightHand

            val topColor = when {
                isWrong -> Color(0xFFFCA5A5)
                isHit -> Color(0xFF86EFAC)
                isPressed && isTarget -> targetColor
                isPressed -> Color(0xFFBAE6FD)
                isTarget -> targetColor.copy(alpha = 0.85f)
                else -> PianoColors.WhiteKeyTop
            }
            val bottomColor = when {
                isWrong -> PianoColors.WrongRed
                isHit -> PianoColors.HitGreen
                isPressed && isTarget -> if (hand == Hand.LEFT) PianoColors.LeftHandDark else PianoColors.RightHandDark
                isPressed -> Color(0xFF7DD3FC)
                isTarget -> targetColor
                else -> PianoColors.WhiteKeyBottom
            }

            val topOffset = if (isPressed) 8f else 5f
            val keyPad = 1.5f
            val keyW = (whiteWidth - keyPad * 2f).coerceAtLeast(1f)
            val keyH = (h - topOffset - 4f).coerceAtLeast(1f)

            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(topColor, bottomColor),
                    startY = topOffset,
                    endY = h
                ),
                topLeft = Offset(left + keyPad, topOffset),
                size = Size(keyW, keyH),
                cornerRadius = CornerRadius(10f, 10f)
            )

            drawRoundRect(
                color = Color(0x33000000),
                topLeft = Offset(left + keyPad, topOffset),
                size = Size(keyW, keyH),
                cornerRadius = CornerRadius(10f, 10f),
                style = Stroke(width = 1.2f)
            )

            // Bottom depth lip on unpressed keys
            if (!isPressed) {
                drawRoundRect(
                    color = if (isTarget) Color(0x33000000) else Color(0x22000000),
                    topLeft = Offset(left + keyPad + 1f, h - 10f),
                    size = Size(keyW - 2f, 6f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }

            // Highlight dot for Middle C (C4)
            if (midi == 60 && !isTarget) {
                drawCircle(
                    color = PianoColors.RightHand.copy(alpha = 0.7f),
                    radius = (whiteWidth * 0.08f).coerceIn(3f, 6f),
                    center = Offset(left + whiteWidth / 2f, h - whiteWidth * 0.85f)
                )
            }

            // Finger badge when this key is a target
            val finger = targetFingers[midi]
            if (isTarget && finger != null && finger in 1..5) {
                drawFingerBadge(
                    center = Offset(left + whiteWidth / 2f, h * 0.70f),
                    radius = (whiteWidth * 0.27f).coerceIn(10f, 19f),
                    finger = finger,
                    bgColor = if (hand == Hand.LEFT) PianoColors.LeftHandDark else PianoColors.RightHandDark,
                    paint = fingerBadgePaint
                )
            }

            // Note label
            if (notationStyle != NotationStyle.NONE) {
                val showOctave = NoteUtils.pitchClass(midi) == 0 // Show octave on C keys
                val label = NoteUtils.noteName(midi, notationStyle, includeOctave = showOctave)
                whiteLabelPaint.textSize = (whiteWidth * 0.29f).coerceIn(11f, 22f)
                whiteLabelPaint.color = when {
                    isTarget || isPressed || isHit || isWrong -> android.graphics.Color.WHITE
                    midi == 60 -> android.graphics.Color.rgb(2, 132, 199)
                    else -> android.graphics.Color.rgb(51, 65, 85)
                }
                drawContext.canvas.nativeCanvas.drawText(
                    label,
                    left + whiteWidth / 2f,
                    h - (whiteWidth * 0.24f).coerceIn(10f, 22f),
                    whiteLabelPaint
                )
            }
        }

        // 3. Black keys (drawn over white keys)
        blackKeys.forEach { midi ->
            val (leftFrac, rightFrac) = NoteUtils.keyHorizontalFraction(midi, midiRange)
            val left = leftFrac * w
            val keyW = ((rightFrac - leftFrac) * w).coerceAtLeast(1f)
            val isPressed = midi in pressedMidis
            val isTarget = midi in targetMidis
            val isHit = midi in hitMidis
            val isWrong = midi in wrongMidis
            val hand = targetHands[midi] ?: Hand.RIGHT
            val targetColor = if (hand == Hand.LEFT) PianoColors.LeftHand else PianoColors.RightHand

            val topColor = when {
                isWrong -> Color(0xFFF87171)
                isHit -> Color(0xFF4ADE80)
                isPressed && isTarget -> targetColor
                isPressed -> Color(0xFF38BDF8)
                isTarget -> targetColor.copy(alpha = 0.92f)
                else -> PianoColors.BlackKeyTop
            }
            val bottomColor = when {
                isWrong -> PianoColors.WrongRed
                isHit -> PianoColors.HitGreen
                isPressed -> Color(0xFF0369A1)
                isTarget -> if (hand == Hand.LEFT) PianoColors.LeftHandDark else PianoColors.RightHandDark
                else -> PianoColors.BlackKeyBottom
            }

            // Soft drop shadow
            drawRoundRect(
                color = Color(0x66000000),
                topLeft = Offset(left + 2f, 5f),
                size = Size(keyW, blackHeight + 4f),
                cornerRadius = CornerRadius(8f, 8f)
            )

            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(topColor, bottomColor),
                    startY = 5f,
                    endY = blackHeight
                ),
                topLeft = Offset(left, if (isPressed) 7f else 4f),
                size = Size(keyW, blackHeight - (if (isPressed) 2f else 0f)),
                cornerRadius = CornerRadius(7f, 7f)
            )

            // Glossy inner edge
            if (!isPressed && !isTarget) {
                drawRoundRect(
                    color = Color(0x28FFFFFF),
                    topLeft = Offset(left + keyW * 0.14f, 8f),
                    size = Size(keyW * 0.72f, blackHeight * 0.78f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }

            val finger = targetFingers[midi]
            if (isTarget && finger != null && finger in 1..5) {
                drawFingerBadge(
                    center = Offset(left + keyW / 2f, blackHeight - keyW * 0.65f),
                    radius = (keyW * 0.36f).coerceIn(8f, 14f),
                    finger = finger,
                    bgColor = Color(0xCC0F172A),
                    paint = fingerBadgePaint
                )
            } else if (notationStyle == NotationStyle.LETTER && keyW > 22f) {
                val label = NoteUtils.noteName(midi, NotationStyle.LETTER)
                blackLabelPaint.textSize = (keyW * 0.36f).coerceIn(9f, 14f)
                drawContext.canvas.nativeCanvas.drawText(
                    label,
                    left + keyW / 2f,
                    blackHeight - 10f,
                    blackLabelPaint
                )
            }
        }
    }
}

private fun DrawScope.drawFingerBadge(
    center: Offset,
    radius: Float,
    finger: Int,
    bgColor: Color,
    paint: Paint
) {
    drawCircle(color = bgColor, radius = radius, center = center)
    drawCircle(color = Color.White.copy(alpha = 0.75f), radius = radius, center = center, style = Stroke(1.8f))
    paint.textSize = radius * 1.15f
    val baseline = center.y - (paint.descent() + paint.ascent()) / 2f
    drawContext.canvas.nativeCanvas.drawText(finger.toString(), center.x, baseline, paint)
}

private fun hitTestKey(
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    midiRange: IntRange,
    whiteKeys: List<Int>,
    blackKeys: List<Int>
): Int? {
    if (x < 0f || x > width || y < 0f || y > height) return null
    val blackHeight = height * 0.60f

    // Black keys take priority in upper 60% of keyboard
    if (y <= blackHeight) {
        blackKeys.forEach { midi ->
            val (leftFrac, rightFrac) = NoteUtils.keyHorizontalFraction(midi, midiRange)
            if (x in (leftFrac * width)..(rightFrac * width)) {
                return midi
            }
        }
    }

    val totalWhite = whiteKeys.size.coerceAtLeast(1)
    val whiteIndex = ((x / width) * totalWhite).toInt().coerceIn(0, whiteKeys.lastIndex)
    return whiteKeys.getOrNull(whiteIndex)
}
