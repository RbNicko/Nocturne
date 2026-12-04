package com.nocturne.player.ui.components

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nocturne.player.data.AudioQualityInfo
import com.nocturne.player.data.formatKhz
import com.nocturne.player.ui.theme.Accent
import com.nocturne.player.ui.theme.TextPrimary
import com.nocturne.player.ui.theme.TextSecondary
import java.util.Locale

/** "Volumen del sistema: 6/15". */
fun readVolumeText(context: Context): String {
    val audioManager = context.getSystemService(AudioManager::class.java)
        ?: return ""

    val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
    val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)

    return "Volumen del sistema: $current/$max"
}

private data class OutputInfo(
    val deviceName: String,
    val systemSampleRate: Int?
)

// Elige el dispositivo de salida más "externo" que esté conectado.
private fun readOutputInfo(context: Context): OutputInfo {
    val audioManager = context.getSystemService(AudioManager::class.java)
        ?: return OutputInfo("No disponible", null)

    fun priority(type: Int): Int = when (type) {
        AudioDeviceInfo.TYPE_USB_DEVICE,
        AudioDeviceInfo.TYPE_USB_HEADSET -> 0

        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> 1

        AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
        AudioDeviceInfo.TYPE_WIRED_HEADSET -> 2

        AudioDeviceInfo.TYPE_HDMI -> 3

        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> 4

        else -> 5
    }

    val device = audioManager
        .getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        .minByOrNull { priority(it.type) }

    val typeName = when (device?.type) {
        AudioDeviceInfo.TYPE_USB_DEVICE,
        AudioDeviceInfo.TYPE_USB_HEADSET -> "Dispositivo USB"

        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth"

        AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
        AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Auriculares con cable"

        AudioDeviceInfo.TYPE_HDMI -> "HDMI"

        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Altavoz del teléfono"

        null -> "No disponible"

        else -> "Salida de audio"
    }

    // El nombre del producto solo aporta algo en dispositivos externos.
    val product = device
        ?.takeIf { it.type != AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
        ?.productName
        ?.toString()
        ?.takeIf { it.isNotBlank() }

    val name = if (product != null) "$typeName ($product)" else typeName

    val sampleRate = audioManager
        .getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)
        ?.toIntOrNull()

    return OutputInfo(name, sampleRate)
}

private fun formatSize(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)

    return if (mb >= 1.0) {
        String.format(Locale.getDefault(), "%.1f MB", mb)
    } else {
        String.format(Locale.getDefault(), "%.0f KB", bytes / 1024.0)
    }
}

private fun channelsText(count: Int): String = when (count) {
    1 -> "Mono"
    2 -> "Estéreo"
    else -> "$count canales"
}

/**
 * Contenido de la hoja de calidad: datos reales del archivo y de la salida
 * de audio del teléfono.
 */
@Composable
fun AudioQualityDetails(
    info: AudioQualityInfo?,
    fallbackLabel: String?,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val output = remember { readOutputInfo(context) }

    val sourceRows = buildList {
        if (info != null) {
            add(
                "Formato" to "${info.codec} · " +
                    if (info.lossless) "Sin pérdida" else "Con pérdida"
            )
            add("Categoría" to info.categoryLabel)
            info.sampleRateHz?.let {
                add("Frecuencia de muestreo" to "${formatKhz(it)} kHz")
            }
            info.bitDepth?.let { add("Profundidad de bits" to "$it bit") }
            info.channels?.let { add("Canales" to channelsText(it)) }
            info.bitrateKbps?.let { add("Tasa de bits" to "$it kbps") }
            info.fileSizeBytes?.let {
                add("Tamaño del archivo" to formatSize(it))
            }
        } else if (fallbackLabel != null) {
            add("Calidad" to fallbackLabel)
        }
    }

    val outputRows = buildList {
        add("Dispositivo" to output.deviceName)
        output.systemSampleRate?.let {
            add("Frecuencia del sistema" to "${formatKhz(it)} kHz")
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
    ) {

        QualitySection(
            icon = Icons.Filled.MusicNote,
            title = "Fuente",
            rows = sourceRows,
            isLast = false
        )

        QualitySection(
            icon = Icons.Filled.VolumeUp,
            title = "Salida",
            rows = outputRows,
            isLast = true
        )

        Text(
            text = "Android puede ajustar la frecuencia y la profundidad de bits " +
                "al reproducir, según el dispositivo de salida. Estos datos " +
                "describen el archivo original.",
            color = TextSecondary,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 4.dp, bottom = 28.dp)
        )
    }
}

@Composable
private fun QualitySection(
    icon: ImageVector,
    title: String,
    rows: List<Pair<String, String>>,
    isLast: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // Línea que une una sección con la siguiente.
            .drawBehind {
                if (!isLast) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.15f),
                        start = Offset(16.dp.toPx(), 40.dp.toPx()),
                        end = Offset(16.dp.toPx(), size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }
    ) {

        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Accent,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(
            modifier = Modifier.padding(bottom = 22.dp)
        ) {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            rows.forEach { (label, value) ->
                Text(
                    text = label,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )

                Text(
                    text = value,
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}