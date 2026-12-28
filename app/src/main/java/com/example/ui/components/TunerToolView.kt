package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.audio.TunerEvaluator
import com.example.audio.TunerReading
import com.example.data.model.AhenkProfile
import com.example.ui.theme.ConservatoryEmerald
import com.example.ui.theme.MonoFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TunerToolSection(
    isListening: Boolean,
    isTurkishMode: Boolean,
    toleranceCents: Float,
    reading: TunerReading?,
    micError: String?,
    referenceA4Hz: Double,
    ahenk: AhenkProfile,
    onToggleTurkishMode: (Boolean) -> Unit,
    onToleranceChange: (Float) -> Unit,
    onStartMic: () -> Unit,
    onStopMic: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var permissionDenied by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDenied = false
            onStartMic()
        } else {
            permissionDenied = true
        }
    }

    // Safely stop microphone capture when leaving Tuner tab
    DisposableEffect(Unit) {
        onDispose {
            onStopMic()
        }
    }

    val isInTune = reading?.isInTune == true
    val accentColor by animateColorAsState(
        targetValue = when {
            reading == null -> MaterialTheme.colorScheme.outline
            isInTune -> ConservatoryEmerald
            else -> if (isTurkishMode) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
        },
        label = "tunerAccent"
    )
    val animatedCents by animateFloatAsState(
        targetValue = (reading?.centsDeviation?.toFloat() ?: 0f).coerceIn(-50f, 50f),
        animationSpec = spring(stiffness = 220f, dampingRatio = 0.72f),
        label = "tunerNeedle"
    )

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Mode switcher (Batı 12-TET vs Türk 53 Koma)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !isTurkishMode,
                onClick = { onToggleTurkishMode(false) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("tuner_mode_western"),
                label = { Text("Batı (12-TET)") }
            )
            FilterChip(
                selected = isTurkishMode,
                onClick = { onToggleTurkishMode(true) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("tuner_mode_turkish"),
                label = { Text("Türk (53 Koma)") }
            )
        }

        // Main Gauge Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = if (isInTune) 2.dp else 1.dp,
                color = if (isInTune) ConservatoryEmerald else MaterialTheme.colorScheme.outlineVariant
            ),
            tonalElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isTurkishMode) "YIN Koma Akort" else "YIN Sent Akort",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "A4=${String.format("%.0f", referenceA4Hz)} Hz" +
                            if (isTurkishMode) " · ${ahenk.nameTr}" else "",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Semicircular Tuner Arc + Needle
                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                val inTuneBandColor = ConservatoryEmerald.copy(alpha = 0.28f)
                val needleColor = accentColor
                val bandSweep = (toleranceCents / 50f) * 90f

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    ) {
                        val diameter = minOf(size.width * 0.86f, size.height * 1.72f)
                        val radius = diameter / 2f
                        val center = Offset(size.width / 2f, size.height - 10f)
                        val topLeft = Offset(center.x - radius, center.y - radius)
                        val arcSize = Size(diameter, diameter)

                        // Base arc (-180..0)
                        drawArc(
                            color = trackColor,
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = 16f, cap = StrokeCap.Round)
                        )

                        // Tolerance green zone around 270 deg (top center)
                        drawArc(
                            color = inTuneBandColor,
                            startAngle = 270f - bandSweep,
                            sweepAngle = bandSweep * 2f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = 18f, cap = StrokeCap.Round)
                        )

                        // Major tick marks (-50, -25, 0, +25, +50 cents)
                        listOf(-50f, -25f, 0f, 25f, 50f).forEach { cent ->
                            val angleDeg = 270f + (cent / 50f) * 86f
                            val rad = angleDeg * (PI / 180.0)
                            val innerR = radius - 22f
                            val outerR = radius + 4f
                            drawLine(
                                color = if (cent == 0f) ConservatoryEmerald else trackColor,
                                start = Offset(
                                    center.x + (cos(rad) * innerR).toFloat(),
                                    center.y + (sin(rad) * innerR).toFloat()
                                ),
                                end = Offset(
                                    center.x + (cos(rad) * outerR).toFloat(),
                                    center.y + (sin(rad) * outerR).toFloat()
                                ),
                                strokeWidth = if (cent == 0f) 5f else 3f
                            )
                        }

                        // Needle
                        val needleAngleDeg = 270f + (animatedCents / 50f) * 86f
                        val nRad = needleAngleDeg * (PI / 180.0)
                        val needleEnd = Offset(
                            center.x + (cos(nRad) * (radius - 10f)).toFloat(),
                            center.y + (sin(nRad) * (radius - 10f)).toFloat()
                        )
                        drawLine(
                            color = needleColor,
                            start = center,
                            end = needleEnd,
                            strokeWidth = 7f,
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = needleColor,
                            radius = 11f,
                            center = center
                        )
                    }

                    // Large detected note readout tucked under the arc
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(bottom = 18.dp)
                    ) {
                        Text(
                            text = reading?.noteLabelTr ?: if (isListening) "Dinleniyor..." else "—",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                        Text(
                            text = reading?.subtitle ?: if (isListening) "Tek ses çalın veya söyleyin" else "Başlamak için mikrofonu açın",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Exact numeric deviation strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    MetricBox(
                        label = "Ölçülen",
                        value = reading?.let { String.format("%.1f Hz", it.frequencyHz) } ?: "—"
                    )
                    MetricBox(
                        label = "Sent Sapma",
                        value = reading?.let {
                            val sign = if (it.centsDeviation >= 0) "+" else ""
                            "$sign${String.format("%.1f", it.centsDeviation)}"
                        } ?: "—",
                        highlightColor = accentColor
                    )
                    MetricBox(
                        label = "Koma Sapma",
                        value = reading?.let {
                            val sign = if (it.commaDeviation >= 0) "+" else ""
                            "$sign${String.format("%.2f", it.commaDeviation)}"
                        } ?: "—",
                        highlightColor = if (isTurkishMode) accentColor else null
                    )
                }

                if (reading != null) {
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Algılama Güveni",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "%${(reading.confidence * 100).toInt()} · Hedef ${String.format("%.1f", reading.targetHz)} Hz",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LinearProgressIndicator(
                            progress = { reading.confidence.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                            color = accentColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }

                // Start / Stop Mic button
                Button(
                    onClick = {
                        if (isListening) {
                            onStopMic()
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                permissionDenied = false
                                onStartMic()
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("tuner_mic_toggle_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isListening) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (isListening) "Mikrofonu Durdur" else "Mikrofonu Başlat (Cihaz İçi)")
                }
            }
        }

        // Tolerance configuration card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Akort Toleransı", style = MaterialTheme.typography.titleSmall)
                    val komaTol = toleranceCents / TunerEvaluator.CENTS_PER_COMMA
                    Text(
                        text = "±${toleranceCents.toInt()} sent (±${String.format("%.2f", komaTol)} koma)",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = toleranceCents,
                    onValueChange = onToleranceChange,
                    valueRange = 2f..25f,
                    steps = 22,
                    modifier = Modifier.testTag("tuner_tolerance_slider")
                )
                Text(
                    text = "Ses işleme tamamen cihaz üzerinde YIN algoritması ile yapılır; kayıt veya veri dışarı gönderilmez.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (permissionDenied || micError != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MicOff,
                        contentDescription = "Mikrofon hatası",
                        tint = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = micError
                            ?: "Mikrofon izni reddedildi. Akort cihazını kullanmak için tekrar deneyip izin verin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricBox(
    label: String,
    value: String,
    highlightColor: androidx.compose.ui.graphics.Color? = null
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
            fontWeight = FontWeight.SemiBold,
            color = highlightColor ?: MaterialTheme.colorScheme.onSurface
        )
    }
}
