package com.piano.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.piano.app.data.Clef
import com.piano.app.data.InputMode
import com.piano.app.data.Lesson
import com.piano.app.data.LessonCatalog
import com.piano.app.data.LessonModule
import com.piano.app.data.LessonProgress
import com.piano.app.data.VisualMode
import com.piano.app.ui.theme.PianoColors

@Composable
fun HomeScreen(
    progressMap: Map<String, LessonProgress>,
    streakDays: Int,
    inputMode: InputMode,
    visualMode: VisualMode,
    midiDeviceName: String?,
    micError: String?,
    onSelectInputMode: (InputMode) -> Unit,
    onSelectVisualMode: (VisualMode) -> Unit,
    onOpenLesson: (Lesson) -> Unit,
    onOpenFreePlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalStarsEarned = progressMap.values.sumOf { it.bestStars }
    val maxStars = LessonCatalog.allLessons.size * 3
    val completedLessons = progressMap.values.count { it.completedCount > 0 }
    val overallProgress = if (LessonCatalog.allLessons.isEmpty()) 0f
    else completedLessons.toFloat() / LessonCatalog.allLessons.size

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(PianoColors.Background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(PianoColors.RightHand, PianoColors.LeftHand)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Piano,
                            contentDescription = null,
                            tint = Color(0xFF0A0F1A),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Piano",
                            style = MaterialTheme.typography.headlineLarge,
                            color = PianoColors.TextPrimary
                        )
                        Text(
                            text = "$completedLessons de ${LessonCatalog.allLessons.size} lições concluídas",
                            style = MaterialTheme.typography.labelMedium,
                            color = PianoColors.TextSecondary
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBadge(
                        icon = Icons.Rounded.LocalFireDepartment,
                        value = "${streakDays}d",
                        tint = PianoColors.OrangeStreak
                    )
                    StatBadge(
                        icon = Icons.Rounded.Star,
                        value = "$totalStarsEarned/$maxStars",
                        tint = PianoColors.Gold
                    )
                }
            }
        }

        // Overall progress bar
        item {
            LinearProgressIndicator(
                progress = { overallProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(99.dp)),
                color = PianoColors.RightHand,
                trackColor = PianoColors.SurfaceElevated
            )
        }

        // Quick Preferences Card (Input mode + visual mode)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(PianoColors.Surface)
                    .border(1.dp, PianoColors.SurfaceBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Como você quer tocar?",
                    style = MaterialTheme.typography.titleMedium,
                    color = PianoColors.TextPrimary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChoiceChipCard(
                        icon = Icons.Rounded.TouchApp,
                        label = "Tela",
                        selected = inputMode == InputMode.TOUCH,
                        onClick = { onSelectInputMode(InputMode.TOUCH) },
                        modifier = Modifier.weight(1f)
                    )
                    ChoiceChipCard(
                        icon = Icons.Rounded.Mic,
                        label = "Microfone",
                        selected = inputMode == InputMode.MICROPHONE,
                        onClick = { onSelectInputMode(InputMode.MICROPHONE) },
                        modifier = Modifier.weight(1f)
                    )
                    ChoiceChipCard(
                        icon = Icons.Rounded.Piano,
                        label = "MIDI",
                        selected = inputMode == InputMode.MIDI,
                        onClick = { onSelectInputMode(InputMode.MIDI) },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (inputMode == InputMode.MIDI) {
                    Text(
                        text = if (midiDeviceName != null) {
                            "Conectado: $midiDeviceName"
                        } else {
                            "Conecte um teclado via cabo USB ou Bluetooth MIDI."
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (midiDeviceName != null) PianoColors.HitGreen else PianoColors.TextSecondary
                    )
                } else if (inputMode == InputMode.MICROPHONE && micError != null) {
                    Text(
                        text = micError,
                        style = MaterialTheme.typography.labelMedium,
                        color = PianoColors.WrongRed
                    )
                } else if (inputMode == InputMode.MICROPHONE) {
                    Text(
                        text = "Ideal para tocar uma nota por vez em piano acústico ou teclado.",
                        style = MaterialTheme.typography.labelMedium,
                        color = PianoColors.TextSecondary
                    )
                }

                // Visual style toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Visualização:",
                        style = MaterialTheme.typography.labelMedium,
                        color = PianoColors.TextSecondary
                    )
                    VisualModeChip(
                        icon = Icons.Rounded.MusicNote,
                        label = "Partitura",
                        selected = visualMode == VisualMode.SHEET_MUSIC,
                        onClick = { onSelectVisualMode(VisualMode.SHEET_MUSIC) },
                        modifier = Modifier.weight(1f)
                    )
                    VisualModeChip(
                        icon = Icons.Rounded.ViewStream,
                        label = "Notas Caindo",
                        selected = visualMode == VisualMode.FALLING_NOTES,
                        onClick = { onSelectVisualMode(VisualMode.FALLING_NOTES) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Free Play Hero Card
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF0C4A6E), Color(0xFF312E81))
                        )
                    )
                    .border(1.dp, PianoColors.RightHand.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenFreePlay)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = PianoColors.Gold,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Piano Livre",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "Toque livremente, descubra acordes e troque o timbre",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFE0F2FE)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(PianoColors.RightHand),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Abrir Piano Livre",
                        tint = Color(0xFF062032),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // Progressive Lesson Modules
        items(LessonCatalog.modules, key = { it.id }) { module ->
            ModuleSection(
                module = module,
                progressMap = progressMap,
                onOpenLesson = onOpenLesson
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun StatBadge(
    icon: ImageVector,
    value: String,
    tint: Color
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(PianoColors.Surface)
            .border(1.dp, PianoColors.SurfaceBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = PianoColors.TextPrimary
        )
    }
}

@Composable
private fun ChoiceChipCard(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) PianoColors.RightHand.copy(alpha = 0.18f) else PianoColors.SurfaceElevated)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) PianoColors.RightHand else PianoColors.SurfaceBorder,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) PianoColors.RightHand else PianoColors.TextSecondary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) PianoColors.RightHand else PianoColors.TextPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun VisualModeChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) PianoColors.LeftHand.copy(alpha = 0.2f) else PianoColors.SurfaceElevated)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) PianoColors.LeftHand else PianoColors.SurfaceBorder,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) PianoColors.LeftHand else PianoColors.TextSecondary,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) PianoColors.LeftHand else PianoColors.TextPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun ModuleSection(
    module: LessonModule,
    progressMap: Map<String, LessonProgress>,
    onOpenLesson: (Lesson) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(PianoColors.SurfaceElevated)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "MÓDULO ${module.number}",
                    style = MaterialTheme.typography.labelSmall,
                    color = PianoColors.RightHand
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = module.title,
                style = MaterialTheme.typography.titleLarge,
                color = PianoColors.TextPrimary
            )
        }
        Text(
            text = module.description,
            style = MaterialTheme.typography.bodyMedium,
            color = PianoColors.TextSecondary
        )

        module.lessons.forEach { lesson ->
            val progress = progressMap[lesson.id]
            LessonCard(
                lesson = lesson,
                stars = progress?.bestStars ?: 0,
                bestAccuracy = progress?.bestAccuracy ?: 0,
                onClick = { onOpenLesson(lesson) }
            )
        }
    }
}

@Composable
private fun LessonCard(
    lesson: Lesson,
    stars: Int,
    bestAccuracy: Int,
    onClick: () -> Unit
) {
    val accent = when (lesson.clef) {
        Clef.BASS -> PianoColors.LeftHand
        Clef.GRAND -> PianoColors.Gold
        Clef.TREBLE -> PianoColors.RightHand
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(PianoColors.Surface)
            .border(
                width = 1.dp,
                color = if (stars > 0) accent.copy(alpha = 0.35f) else PianoColors.SurfaceBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${lesson.order}",
                style = MaterialTheme.typography.titleLarge,
                color = accent
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = lesson.title,
                style = MaterialTheme.typography.titleMedium,
                color = PianoColors.TextPrimary
            )
            Text(
                text = lesson.subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = PianoColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(5.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(PianoColors.SurfaceElevated)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = lesson.difficultyLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
                Text(
                    text = "${lesson.bpm} BPM",
                    style = MaterialTheme.typography.labelSmall,
                    color = PianoColors.TextMuted
                )
                if (bestAccuracy > 0) {
                    Text(
                        text = "Melhor: $bestAccuracy%",
                        style = MaterialTheme.typography.labelSmall,
                        color = PianoColors.HitGreen
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(horizontalAlignment = Alignment.End) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                repeat(3) { idx ->
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = if (idx < stars) PianoColors.Gold else PianoColors.SurfaceBorder,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Iniciar lição",
                tint = PianoColors.TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
