package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.PackDownloadState
import com.example.audio.SamplePackCatalog
import com.example.ui.components.SamplePackCard
import com.example.ui.components.SectionHeading
import com.example.ui.viewmodel.MainUiState

@Composable
fun FirstLaunchSamplesSheet(
    uiState: MainUiState,
    onDownloadPack: (String) -> Unit,
    onDownloadAllWestern: () -> Unit,
    onCancelDownload: (String) -> Unit,
    onDeletePack: (String) -> Unit,
    onImportLocalUris: (String, List<android.net.Uri>) -> Unit,
    onDownloadCustomUrl: (String, String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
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

    val readyCount = uiState.packStates.values.count { it is PackDownloadState.Ready }
    val anyDownloading = uiState.packStates.values.any { it is PackDownloadState.Downloading }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 820.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF0E3A40),
                                    Color(0xFF165B63),
                                    Color(0xFF28434A)
                                )
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.OfflinePin,
                                        contentDescription = null,
                                        tint = Color(0xFFFFD48B),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Tek Seferlik İndirme · Sonra Tamamen Çevrimdışı",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Gerçek Enstrüman Seslerini Kur",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "PerdeNota sentetik bip tonu kullanmaz. Açık lisanslı (CC0 1.0) gerçek WAV paketlerini bir kez cihazına indirebilir ya da kendi kayıtlarını ekleyebilirsin.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f)
                        )

                        Spacer(Modifier.height(4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onDownloadAllWestern,
                                enabled = !anyDownloading,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("first_launch_download_western")
                            ) {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Batı Paketlerini İndir", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onDismiss,
                                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color.White
                                ),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("first_launch_skip")
                            ) {
                                if (readyCount > 0) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Devam Et")
                                } else {
                                    Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Şimdi Atla")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionHeading(
                title = "Enstrüman Bazlı İndirme",
                subtitle = "İstediğin enstrümanı şimdi seçebilir veya daha sonra Motor sekmesinden ekleyebilirsin."
            )
        }

        items(SamplePackCatalog.packs, key = { it.instrumentId }) { pack ->
            val state = uiState.packStates[pack.instrumentId] ?: PackDownloadState.NotDownloaded
            SamplePackCard(
                pack = pack,
                state = state,
                onDownloadClick = { onDownloadPack(pack.instrumentId) },
                onCancelClick = { onCancelDownload(pack.instrumentId) },
                onDeleteClick = { onDeletePack(pack.instrumentId) },
                onImportLocalClick = {
                    pendingImportId = pack.instrumentId
                    filePicker.launch(arrayOf("audio/wav", "audio/x-wav", "application/zip", "*/*"))
                },
                onDownloadCustomUrl = { url -> onDownloadCustomUrl(pack.instrumentId, url) }
            )
        }

        item {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("first_launch_continue_bottom")
            ) {
                Text(
                    if (readyCount > 0) "Uygulamaya Geç ($readyCount paket hazır)"
                    else "Şimdi Atla (Daha sonra Motor sekmesinden indirebilirim)"
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
