package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.GameStatsEntity
import com.example.data.model.EarCategory
import com.example.data.model.EarQuestion
import com.example.data.model.GameGenerator
import com.example.data.model.TurkishTheoryData
import com.example.ui.theme.BrassGold
import com.example.ui.theme.ConservatoryEmerald
import com.example.ui.theme.MonoFontFamily

@Composable
fun DailyChallengeSection(
    dateKey: String,
    questions: List<EarQuestion>,
    alreadyCompletedToday: Boolean,
    onPlayQuestion: (EarQuestion) -> Unit,
    onQuestionAnswered: (correct: Boolean, q: EarQuestion) -> Unit,
    onCompleteDaily: (scorePercent: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var index by rememberSaveable(dateKey) { mutableIntStateOf(0) }
    var pickedOption by rememberSaveable(dateKey, index) { mutableIntStateOf(-1) }
    var correctCount by rememberSaveable(dateKey) { mutableIntStateOf(0) }
    var finished by rememberSaveable(dateKey) { mutableStateOf(false) }

    val safeQ = questions.getOrNull(index)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Günlük Meydan Okuma · $dateKey",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (alreadyCompletedToday) {
                            "Bugünkü görev tamamlandı! İsterseniz tekrar pratik yapabilirsiniz."
                        } else {
                            "5 karma soru (aralık, akor, mod, dörtlü, makam) · +50 XP bonus"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.86f)
                    )
                }
            }
        }

        if (finished || safeQ == null) {
            val total = questions.size.coerceAtLeast(1)
            val pct = (correctCount * 100) / total
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, ConservatoryEmerald)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Star, contentDescription = null, tint = BrassGold, modifier = Modifier.size(36.dp))
                    Text(
                        text = "Günlük Skor: $correctCount / $total (%$pct)",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Cihaz tarihine göre her gün yeni 5 soru çevrimdışı üretilir.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedButton(
                        onClick = {
                            index = 0
                            pickedOption = -1
                            correctCount = 0
                            finished = false
                        }
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tekrar Çöz")
                    }
                }
            }
        } else {
            LinearProgressIndicator(
                progress = { (index + 1).toFloat() / questions.size.coerceAtLeast(1) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            QuestionCard(
                question = safeQ,
                badgeText = "Soru ${index + 1}/${questions.size} · ${safeQ.category.labelTr}",
                pickedOption = pickedOption,
                onPlay = { onPlayQuestion(safeQ) },
                onPick = { optIdx ->
                    if (pickedOption == -1) {
                        pickedOption = optIdx
                        val ok = optIdx == safeQ.correctIndex
                        if (ok) correctCount++
                        onQuestionAnswered(ok, safeQ)
                    }
                }
            )

            if (pickedOption != -1) {
                Button(
                    onClick = {
                        if (index + 1 < questions.size) {
                            index++
                            pickedOption = -1
                        } else {
                            finished = true
                            val pct = (correctCount * 100) / questions.size.coerceAtLeast(1)
                            onCompleteDaily(pct)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("daily_next_button")
                ) {
                    Text(if (index + 1 < questions.size) "Sonraki Soru" else "Görevi Tamamla")
                }
            }
        }
    }
}

@Composable
fun EarTrainingSection(
    turkishTheory: TurkishTheoryData?,
    stats: GameStatsEntity,
    onPlayQuestion: (EarQuestion) -> Unit,
    onQuestionAnswered: (correct: Boolean, q: EarQuestion) -> Unit,
    modifier: Modifier = Modifier
) {
    var category by rememberSaveable { mutableStateOf(EarCategory.INTERVAL) }
    var roundSeed by rememberSaveable { mutableIntStateOf(0) }
    val question = remember(category, roundSeed, turkishTheory) {
        GameGenerator.generateEarQuestion(category, turkishTheory, idPrefix = "ear_$roundSeed")
    }
    var pickedOption by rememberSaveable(question.id, roundSeed) { mutableIntStateOf(-1) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Live accuracy strip
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Kulak Eğitimi İstatistiği", style = MaterialTheme.typography.titleSmall)
                val acc = if (stats.earTotal > 0) (stats.earCorrect * 100) / stats.earTotal else 0
                Text(
                    text = "${stats.earCorrect}/${stats.earTotal} (%$acc)",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Category chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EarCategory.entries.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = {
                        category = cat
                        roundSeed++
                        pickedOption = -1
                    },
                    modifier = Modifier.testTag("ear_cat_${cat.id}"),
                    label = { Text(cat.labelTr) }
                )
            }
        }

        QuestionCard(
            question = question,
            badgeText = "${category.labelTr} · ${category.subtitleTr}",
            pickedOption = pickedOption,
            onPlay = { onPlayQuestion(question) },
            onPick = { optIdx ->
                if (pickedOption == -1) {
                    pickedOption = optIdx
                    onQuestionAnswered(optIdx == question.correctIndex, question)
                }
            }
        )

        Button(
            onClick = {
                roundSeed++
                pickedOption = -1
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("ear_next_question_button")
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Yeni Soru")
        }
    }
}

@Composable
private fun QuestionCard(
    question: EarQuestion,
    badgeText: String,
    pickedOption: Int,
    onPlay: () -> Unit,
    onPick: (Int) -> Unit
) {
    var showHint by remember(question.id) { mutableStateOf(false) }
    val submitted = pickedOption != -1

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelMedium,
                color = if (question.isTurkish) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
            )
            Text(question.promptTr, style = MaterialTheme.typography.titleMedium)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onPlay,
                    modifier = Modifier.testTag("game_play_audio_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Dinle")
                }
                OutlinedButton(onClick = { showHint = !showHint }) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("İpucu")
                }
            }

            AnimatedVisibility(visible = showHint) {
                Text(
                    text = question.hintTr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            question.options.forEachIndexed { idx, opt ->
                val isCorrect = idx == question.correctIndex
                val picked = idx == pickedOption
                val bg = when {
                    submitted && isCorrect -> MaterialTheme.colorScheme.tertiaryContainer
                    submitted && picked && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                }
                val border = when {
                    submitted && isCorrect -> ConservatoryEmerald
                    submitted && picked && !isCorrect -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.outlineVariant
                }
                Surface(
                    onClick = { onPick(idx) },
                    shape = RoundedCornerShape(12.dp),
                    color = bg,
                    border = BorderStroke(1.dp, border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("game_opt_$idx")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(opt, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        if (submitted && isCorrect) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Doğru", tint = ConservatoryEmerald, modifier = Modifier.size(18.dp))
                        } else if (submitted && picked) {
                            Icon(Icons.Rounded.Close, contentDescription = "Yanlış", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            AnimatedVisibility(visible = submitted) {
                Text(
                    text = question.explanationTr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
