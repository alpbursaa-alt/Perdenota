package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.PackDownloadState
import com.example.audio.SamplePackCatalog
import com.example.data.model.InstrumentStatus
import com.example.data.model.MusicSection
import com.example.ui.components.SamplePackCard
import com.example.ui.components.SectionHeading
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.MainUiState

@Composable
fun AudioEngineScreen(
    uiState: MainUiState,
    onSetReferenceA4Hz: (Double) -> Unit,
    onSetAhenkId: (String) -> Unit,
    onSetMasterVolume: (Float) -> Unit,
    onSetAttackScale: (Float) -> Unit,
    onSetReleaseScale: (Float) -> Unit,
    onRescanSamples: () -> Unit,
    onTestInstrument: (String) -> Unit,
    onStopAll: () -> Unit,
    onDownloadPack: (String) -> Unit = {},
    onDownloadAllWestern: () -> Unit = {},
    onCancelPackDownload: (String) -> Unit = {},
    onDeletePack: (String) -> Unit = {},
    onImportLocalUris: (String, List<Uri>) -> Unit = { _, _ -> },
    onDownloadCustomUrl: (String, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var guideExpanded by rememberSaveable { mutableStateOf(false) }
    var manifestExpanded by rememberSaveable { mutableStateOf(false) }
    var pendingImportId by remember { mutableStateOf<String?>(null) }
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        val id = pendingImportId
        if (id != null && uris.isNotEmpty()) {
            onImportLocalUris(id, uris)
        }
        pendingImportId = null
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 820.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Studio Hero Banner
        item {
            val previewPainter = if (LocalInspectionMode.current) {
                painterResource(R.drawable.img_studio_engine)
            } else {
                null
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 7.5f),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = R.drawable.img_studio_engine,
                        contentDescription = "Ses motoru görseli",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0x99102A30), Color(0xE60B1E23))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "44.1 kHz · 16 Ses · Hermite Kübik",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = "${uiState.readyInstrumentCount}/8 hazır",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                color = Color(0xFFFFD48B)
                            )
                        }
                        Column {
                            Text(
                                text = "Ses Motoru ve Akort",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Sentetik/bip tonu yok · Gerçek WAV kayıtları + pürüzsüz döngü ve koma yeniden örnekleme",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }
                }
            }
        }

        // Quick Action Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onRescanSamples,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("studio_rescan_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Örnekleri Yeniden Tara")
                }
                OutlinedButton(
                    onClick = onStopAll,
                    modifier = Modifier.testTag("studio_stop_all_button")
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sustur")
                }
            }
        }

        // Reference A4 Frequency Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text("Referans Frekansı (A4 / La)", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "${String.format("%.1f", uiState.settings.referenceA4Hz)} Hz",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = uiState.settings.referenceA4Hz.toFloat(),
                        onValueChange = { onSetReferenceA4Hz(it.toDouble()) },
                        valueRange = 415f..466f,
                        modifier = Modifier.testTag("studio_a4_slider")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            415.0 to "415 Hz (Barok)",
                            432.0 to "432 Hz",
                            440.0 to "440 Hz (Std)",
                            442.0 to "442 Hz (Ork)"
                        ).forEach { (hz, label) ->
                            val selected = kotlin.math.abs(uiState.settings.referenceA4Hz - hz) < 0.6
                            FilterChip(
                                selected = selected,
                                onClick = { onSetReferenceA4Hz(hz) },
                                modifier = Modifier.testTag("studio_preset_${hz.toInt()}"),
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }

        // Turkish Ahenk Card
        item {
            val ahenkler = uiState.turkishTheory?.ahenkler.orEmpty()
            val selectedAhenk = uiState.currentAhenk
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text("Türk Müziği Ahenk Seçimi", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ahenkler.forEach { profile ->
                            val selected = profile.id == selectedAhenk.id
                            FilterChip(
                                selected = selected,
                                onClick = { onSetAhenkId(profile.id) },
                                modifier = Modifier.testTag("ahenk_chip_${profile.id}"),
                                label = {
                                    Text("${profile.nameTr} (${if (profile.commaOffsetFromWritten >= 0) "+" else ""}${profile.commaOffsetFromWritten}K)")
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.secondary
                                )
                            )
                        }
                    }
                    Text(
                        text = selectedAhenk.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (selectedAhenk.kontrolEdilmeli) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f))
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = "Kontrol edilmeli",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Kontrol edilmeli: ${selectedAhenk.kontrolNotu.orEmpty()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        // Volume & Envelope Controls
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Mikser ve Zarf (Yumuşak Giriş / Bitiş)", style = MaterialTheme.typography.titleMedium)

                    LabeledSliderRow(
                        label = "Ana Ses Seviyesi",
                        valueText = "%${(uiState.settings.masterVolume * 100).toInt()}",
                        value = uiState.settings.masterVolume,
                        valueRange = 0f..1f,
                        onValueChange = onSetMasterVolume,
                        testTag = "studio_volume_slider"
                    )
                    LabeledSliderRow(
                        label = "Giriş (Attack) Çarpanı",
                        valueText = "${String.format("%.2f", uiState.settings.attackScale)}×",
                        value = uiState.settings.attackScale,
                        valueRange = 0.25f..3.0f,
                        onValueChange = onSetAttackScale,
                        testTag = "studio_attack_slider"
                    )
                    LabeledSliderRow(
                        label = "Bitiş (Release) Çarpanı",
                        valueText = "${String.format("%.2f", uiState.settings.releaseScale)}×",
                        value = uiState.settings.releaseScale,
                        valueRange = 0.25f..3.0f,
                        onValueChange = onSetReleaseScale,
                        testTag = "studio_release_slider"
                    )
                }
            }
        }

        // Open-licensed CC0 Sample Packs Downloader & Local SAF Import
        item {
            SectionHeading(
                title = "Ses Paketleri (Tek Seferlik İndir)",
                subtitle = "Açık lisanslı (CC0 1.0) kayıtlar bir kez cihaz belleğine iner; ardından tamamen çevrimdışı çalışır."
            )
        }

        item {
            val anyDownloading = uiState.packStates.values.any { it is PackDownloadState.Downloading }
            OutlinedButton(
                onClick = onDownloadAllWestern,
                enabled = !anyDownloading,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("studio_download_all_western")
            ) {
                Text("Eksik Batı Paketlerini Toplu İndir (CC0 1.0)")
            }
        }

        items(SamplePackCatalog.packs, key = { "pack_${it.instrumentId}" }) { pack ->
            val st = uiState.packStates[pack.instrumentId] ?: PackDownloadState.NotDownloaded
            SamplePackCard(
                pack = pack,
                state = st,
                onDownloadClick = { onDownloadPack(pack.instrumentId) },
                onCancelClick = { onCancelPackDownload(pack.instrumentId) },
                onDeleteClick = { onDeletePack(pack.instrumentId) },
                onImportLocalClick = {
                    pendingImportId = pack.instrumentId
                    filePicker.launch(arrayOf("audio/wav", "audio/x-wav", "application/zip", "*/*"))
                },
                onDownloadCustomUrl = { url -> onDownloadCustomUrl(pack.instrumentId, url) }
            )
        }

        // Instrument Status List
        item {
            SectionHeading(
                title = "Enstrüman Örnek Klasörleri",
                subtitle = "Eksik enstrümanlarda uyarı gösterilir; hiçbir zaman yapay ton üretilmez."
            )
        }

        items(uiState.instrumentStatuses, key = { it.manifest.id }) { status ->
            InstrumentStatusCard(
                status = status,
                onTestClick = { onTestInstrument(status.manifest.id) }
            )
        }

        // Expandable Naming & Folder Guide
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { guideExpanded = !guideExpanded }
                            .padding(16.dp)
                            .testTag("studio_toggle_readme"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Klasör ve Adlandırma Rehberi", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "assets/samples/README_ORNEKLER.md",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (guideExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (guideExpanded) "Gizle" else "Göster"
                        )
                    }
                    AnimatedVisibility(visible = guideExpanded) {
                        Text(
                            text = uiState.readmeGuideText.ifBlank {
                                "Rehber dosyası bulunamadı: assets/samples/README_ORNEKLER.md"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(14.dp)
                        )
                    }
                }
            }
        }

        // Expandable samples_manifest.json preview
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { manifestExpanded = !manifestExpanded }
                            .padding(16.dp)
                            .testTag("studio_toggle_manifest"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Code,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Manifest JSON Önizlemesi", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "assets/samples/samples_manifest.json",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (manifestExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (manifestExpanded) "Gizle" else "Göster"
                        )
                    }
                    AnimatedVisibility(visible = manifestExpanded) {
                        Text(
                            text = uiState.manifestRawJson,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .horizontalScroll(rememberScrollState())
                                .padding(14.dp)
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun LabeledSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                valueText,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun InstrumentStatusCard(
    status: InstrumentStatus,
    onTestClick: () -> Unit
) {
    val isTurkish = status.manifest.section == MusicSection.TURKISH
    val accent = if (isTurkish) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    val statusColor = if (status.hasSamples) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("studio_instrument_card_${status.manifest.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (status.hasSamples) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.error.copy(alpha = 0.3f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = status.manifest.nameTr,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = accent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = if (isTurkish) "Türk" else "Batı",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (status.manifest.supportsLoop) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    text = "Döngü",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "assets/samples/${status.manifest.id}/",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onTestClick,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = accent),
                    modifier = Modifier.testTag("studio_test_${status.manifest.id}")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Test sesi çal", modifier = Modifier.size(18.dp))
                    Text("Test")
                }
            }

            Text(
                text = if (status.hasSamples) {
                    "${status.loadedSampleCount}/${status.declaredSampleCount} WAV yüklü · Aralık: ${status.manifest.recommendedSpacing}"
                } else {
                    "Örnek eksik (0 WAV). Önerilen: ${status.manifest.recommendedSpacing}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (status.hasSamples) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
            )

            if (status.unmanifestedFiles.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Manifeste eklenmemiş dosyalar: ${status.unmanifestedFiles.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            if (status.missingFiles.isNotEmpty()) {
                Text(
                    text = "Manifestte olup klasörde bulunamayanlar: ${status.missingFiles.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            if (status.loadError != null) {
                Text(
                    text = "Yükleme hatası: ${status.loadError}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
