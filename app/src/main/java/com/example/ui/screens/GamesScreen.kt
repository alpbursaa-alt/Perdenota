package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BadgeCatalog
import com.example.data.model.EarQuestion
import com.example.data.model.GameGenerator
import com.example.data.model.PerdeDefinition
import com.example.data.model.SingTarget
import com.example.ui.components.DailyChallengeSection
import com.example.ui.components.EarTrainingSection
import com.example.ui.components.EchoMelodyGameSection
import com.example.ui.components.SingTargetGameSection
import com.example.ui.theme.BrassGold
import com.example.ui.theme.ConservatoryEmerald
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.MainUiState

@Composable
fun GamesScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onPlayEarQuestion: (EarQuestion) -> Unit,
    onEarQuestionAnswered: (correct: Boolean, q: EarQuestion) -> Unit,
    onCompleteDaily: (dateKey: String, scorePercent: Int) -> Unit,
    onEchoWin: () -> Unit,
    onSingWin: () -> Unit,
    onShiftOctave: (Int) -> Unit,
    onWesternNoteDown: (Int) -> Unit,
    onWesternNoteUp: (Int) -> Unit,
    onTurkishPerdeDown: (Int, PerdeDefinition) -> Unit,
    onTurkishPerdeUp: (Int) -> Unit,
    onPlayWesternSteps: (List<List<Int>>, Long) -> Unit,
    onPlayTurkishCommas: (List<Int>, Long) -> Unit,
    onStartMicTuner: () -> Unit,
    onStopMicTuner: () -> Unit,
    onSetTunerTurkishMode: (Boolean) -> Unit,
    onPlaySingTarget: (SingTarget) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0=Günlük, 1=Kulak, 2=Tekrar Çal, 3=Söyle, 4=Rozetler
    val todayKey = remember { GameGenerator.todayDateKey() }
    val dailyQuestions = remember(todayKey, uiState.turkishTheory) {
        GameGenerator.generateDailyChallenge(todayKey, uiState.turkishTheory)
    }

    val tabs = listOf(
        Triple(0, "Günlük", Icons.Rounded.CalendarToday),
        Triple(1, "Kulak", Icons.Rounded.Hearing),
        Triple(2, "Tekrar Çal", Icons.Rounded.Piano),
        Triple(3, "Söyle", Icons.Rounded.Mic),
        Triple(4, "Rozetler", Icons.Rounded.EmojiEvents)
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 820.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("games_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Ana sayfaya dön")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Oyunlar & Rozetler", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "Çevrimdışı kulak eğitimi, günlük görev ve başarı rozetleri",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = BrassGold.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = "Lv.${uiState.userProgress.level} · ${uiState.userProgress.totalXp} XP",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEach { (idx, label, icon) ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        modifier = Modifier.testTag("games_tab_$idx"),
                        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(label) }
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> item {
                DailyChallengeSection(
                    dateKey = todayKey,
                    questions = dailyQuestions,
                    alreadyCompletedToday = uiState.gameStats.lastDailyDate == todayKey,
                    onPlayQuestion = onPlayEarQuestion,
                    onQuestionAnswered = onEarQuestionAnswered,
                    onCompleteDaily = { score -> onCompleteDaily(todayKey, score) }
                )
            }

            1 -> item {
                EarTrainingSection(
                    turkishTheory = uiState.turkishTheory,
                    stats = uiState.gameStats,
                    onPlayQuestion = onPlayEarQuestion,
                    onQuestionAnswered = onEarQuestionAnswered
                )
            }

            2 -> item {
                EchoMelodyGameSection(
                    turkishTheory = uiState.turkishTheory,
                    referenceA4Hz = uiState.settings.referenceA4Hz,
                    ahenk = uiState.currentAhenk,
                    westernOctaveStart = uiState.westernOctaveStart,
                    activeWesternMidis = uiState.activeWesternNotes.keys,
                    activeTurkishCommas = uiState.activeTurkishNotes.keys,
                    onShiftOctave = onShiftOctave,
                    onWesternNoteDown = onWesternNoteDown,
                    onWesternNoteUp = onWesternNoteUp,
                    onTurkishPerdeDown = onTurkishPerdeDown,
                    onTurkishPerdeUp = onTurkishPerdeUp,
                    onPlayWesternSteps = onPlayWesternSteps,
                    onPlayTurkishCommas = onPlayTurkishCommas,
                    onWin = onEchoWin
                )
            }

            3 -> item {
                SingTargetGameSection(
                    isMicListening = uiState.isMicListening,
                    reading = uiState.tunerReading,
                    referenceA4Hz = uiState.settings.referenceA4Hz,
                    ahenk = uiState.currentAhenk,
                    onStartMic = onStartMicTuner,
                    onStopMic = onStopMicTuner,
                    onSetTunerTurkishMode = onSetTunerTurkishMode,
                    onPlayTarget = onPlaySingTarget,
                    onWin = onSingWin
                )
            }

            4 -> {
                item {
                    val unlockedCount = uiState.unlockedBadgeIds.size
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Başarı Rozetleri", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "$unlockedCount / ${BadgeCatalog.badges.size} rozet kazanıldı",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Text(
                                text = "Seri: ${uiState.userProgress.currentStreakDays} gün",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                items(BadgeCatalog.badges, key = { it.id }) { badge ->
                    val unlocked = badge.id in uiState.unlockedBadgeIds
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("badge_card_${badge.id}"),
                        shape = RoundedCornerShape(16.dp),
                        color = if (unlocked) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(
                            1.dp,
                            if (unlocked) BrassGold else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(if (unlocked) BrassGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (unlocked) Icons.Rounded.Star else Icons.Rounded.Lock,
                                    contentDescription = if (unlocked) "Kazanıldı" else "Kilitli",
                                    tint = if (unlocked) BrassGold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = badge.titleTr,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = badge.descriptionTr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (unlocked) {
                                Text(
                                    text = "Açıldı",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ConservatoryEmerald
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }
}
