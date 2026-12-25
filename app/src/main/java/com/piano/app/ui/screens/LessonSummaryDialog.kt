package com.piano.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.piano.app.data.LessonSummary
import com.piano.app.ui.theme.PianoColors

@Composable
fun LessonSummaryDialog(
    lessonTitle: String,
    summary: LessonSummary,
    hasNextLesson: Boolean,
    onRetry: () -> Unit,
    onNextLesson: () -> Unit,
    onBackHome: () -> Unit
) {
    val headline = when (summary.stars) {
        3 -> "Espetacular!"
        2 -> "Muito bem!"
        else -> "Bom começo!"
    }

    Dialog(onDismissRequest = onBackHome) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(PianoColors.Surface)
                .border(1.dp, PianoColors.SurfaceBorder, RoundedCornerShape(24.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(3) { idx ->
                    val earned = idx < summary.stars
                    Box(
                        modifier = Modifier
                            .size(if (idx == 1) 58.dp else 46.dp)
                            .clip(CircleShape)
                            .background(
                                if (earned) PianoColors.Gold.copy(alpha = 0.16f)
                                else PianoColors.SurfaceElevated
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = if (earned) PianoColors.Gold else PianoColors.SurfaceBorder,
                            modifier = Modifier.size(if (idx == 1) 38.dp else 30.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = headline,
                style = MaterialTheme.typography.headlineMedium,
                color = PianoColors.TextPrimary
            )
            Text(
                text = lessonTitle,
                style = MaterialTheme.typography.bodyMedium,
                color = PianoColors.TextSecondary
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryStatCard("Precisão", "${summary.accuracy}%", PianoColors.HitGreen, Modifier.weight(1f))
                SummaryStatCard("Pontos", "${summary.score}", PianoColors.RightHand, Modifier.weight(1f))
                SummaryStatCard("Sequência", "${summary.maxCombo}x", PianoColors.Gold, Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "${summary.correctCount} acertos • ${summary.wrongCount} erros",
                style = MaterialTheme.typography.labelMedium,
                color = PianoColors.TextSecondary
            )

            Spacer(modifier = Modifier.height(20.dp))

            if (hasNextLesson) {
                Button(
                    onClick = onNextLesson,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PianoColors.RightHand,
                        contentColor = Color(0xFF062032)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Próxima lição", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            OutlinedButton(
                onClick = onRetry,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Praticar novamente")
            }

            TextButton(onClick = onBackHome) {
                Text("Voltar às aulas", color = PianoColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun SummaryStatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(PianoColors.SurfaceElevated)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = PianoColors.TextSecondary
        )
    }
}
