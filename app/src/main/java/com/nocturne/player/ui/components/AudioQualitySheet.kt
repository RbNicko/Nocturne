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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nocturne.player.R
import com.nocturne.player.data.AudioQualityInfo
import com.nocturne.player.data.formatKhz
import com.nocturne.player.ui.theme.Accent
import com.nocturne.player.ui.theme.TextPrimary
import com.nocturne.player.ui.theme.TextSecondary
import java.util.Locale
import com.nocturne.player.ui.theme.skinCircleShape
import com.nocturne.player.ui.theme.skinIcon
import com.nocturne.player.ui.theme.skinPanel

fun readVolumeText(context: Context): String {
    val audioManager = context.getSystemService(AudioManager::class.java)
        ?: return ""

    val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
    val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)

    return context.getString(R.string.audio_volume_system, current, max)
}

private data class OutputInfo(
    val deviceName: String,
    val systemSampleRate: Int?
)

private fun readOutputInfo(context: Context): OutputInfo {
    val audioManager = context.getSystemService(AudioManager::class.java)
        ?: return OutputInfo(context.getString(R.string.audio_unavailable), null)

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
        AudioDeviceInfo.TYPE_USB_HEADSET -> context.getString(R.string.audio_device_usb)

        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> context.getString(R.string.audio_device_bluetooth)

        AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
        AudioDeviceInfo.TYPE_WIRED_HEADSET -> context.getString(R.string.audio_device_wired)

        AudioDeviceInfo.TYPE_HDMI -> context.getString(R.string.audio_device_hdmi)

        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> context.getString(R.string.audio_device_speaker)

        null -> context.getString(R.string.audio_unavailable)

        else -> context.getString(R.string.audio_device_other)
    }

    val product = device
        ?.takeIf { it.type != AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
        ?.productName
        ?.toString()
        ?.takeIf { it.isNotBlank() }

    val name = if (product != null) {
        context.getString(R.string.audio_device_with_product, typeName, product)
    } else {
        typeName
    }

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

@Composable
private fun channelsText(count: Int): String = when (count) {
    1 -> stringResource(R.string.audio_channels_mono)
    2 -> stringResource(R.string.audio_channels_stereo)
    else -> stringResource(R.string.audio_channels_count, count)
}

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
            val losslessLabel = if (info.lossless) {
                stringResource(R.string.audio_lossless)
            } else {
                stringResource(R.string.audio_lossy)
            }
            add(
                stringResource(R.string.audio_format) to
                    stringResource(R.string.audio_format_value, info.codec, losslessLabel)
            )
            add(stringResource(R.string.audio_category) to info.categoryLabel(context))
            info.sampleRateHz?.let {
                add(
                    stringResource(R.string.audio_sample_rate) to
                        stringResource(R.string.audio_khz_value, formatKhz(it))
                )
            }
            info.bitDepth?.let {
                add(
                    stringResource(R.string.audio_bit_depth) to
                        stringResource(R.string.audio_bit_value, it)
                )
            }
            info.channels?.let {
                add(stringResource(R.string.audio_channels) to channelsText(it))
            }
            info.bitrateKbps?.let {
                add(
                    stringResource(R.string.audio_bitrate) to
                        stringResource(R.string.audio_kbps_value, it)
                )
            }
            info.fileSizeBytes?.let {
                add(stringResource(R.string.audio_file_size) to formatSize(it))
            }
        } else if (fallbackLabel != null) {
            add(stringResource(R.string.audio_quality_row) to fallbackLabel)
        }
    }

    val outputRows = buildList {
        add(stringResource(R.string.audio_device) to output.deviceName)
        output.systemSampleRate?.let {
            add(
                stringResource(R.string.audio_system_rate) to
                    stringResource(R.string.audio_khz_value, formatKhz(it))
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
    ) {

        QualitySection(
            icon = skinIcon(Icons.Filled.MusicNote),
            title = stringResource(R.string.audio_source_section),
            rows = sourceRows,
            isLast = false
        )

        QualitySection(
            icon = skinIcon(Icons.Filled.VolumeUp),
            title = stringResource(R.string.audio_output_section),
            rows = outputRows,
            isLast = true
        )

        Text(
            text = stringResource(R.string.audio_quality_note),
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
                .clip(skinCircleShape())
                .background(Color.White.copy(alpha = 0.08f))
                .skinPanel(skinCircleShape()),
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