package com.nocturne.player.ui.screens

import androidx.compose.ui.res.stringResource
import com.nocturne.player.R

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nocturne.player.ui.theme.Accent
import com.nocturne.player.ui.theme.SurfaceDark
import com.nocturne.player.ui.theme.TextPrimary
import com.nocturne.player.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.roundToLong
import com.nocturne.player.ui.theme.skinIcon
import com.nocturne.player.ui.theme.skinPanel
import com.nocturne.player.ui.theme.skinShape

private const val MAX_VIDEO_OFFSET_MS = 10_000L
private const val VIDEO_OFFSET_STEP_MS = 50L

@Composable
internal fun VideoOffsetDialog(
    initialOffsetMs: Long,
    onDismiss: () -> Unit,
    onApply: (Long) -> Unit
) {
    var draftMs by remember(initialOffsetMs) {
        mutableLongStateOf(initialOffsetMs.coerceIn(-MAX_VIDEO_OFFSET_MS, MAX_VIDEO_OFFSET_MS))
    }
    var input by remember(initialOffsetMs) {
        mutableStateOf(formatOffsetInput(draftMs))
    }

    fun updateDraft(value: Long) {
        draftMs = value.coerceIn(-MAX_VIDEO_OFFSET_MS, MAX_VIDEO_OFFSET_MS)
        input = formatOffsetInput(draftMs)
    }

    fun applyInput() {
        input.replace(',', '.')
            .toDoubleOrNull()
            ?.let { seconds ->
                updateDraft((seconds * 1_000.0).roundToLong())
            }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .clip(skinShape(26.dp))
                .background(SurfaceDark.copy(alpha = 0.96f))
                .skinPanel(skinShape(26.dp))
                .padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.video_offset_title),
                color = TextPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.video_offset_description),
                color = TextSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                OffsetStepButton(skinIcon(Icons.Filled.Add), stringResource(R.string.video_offset_increase)) {
                    updateDraft(draftMs + VIDEO_OFFSET_STEP_MS)
                }
                Spacer(Modifier.width(12.dp))
                BasicTextField(
                    value = input,
                    onValueChange = { value ->
                        input = value.filter { it.isDigit() || it == '-' || it == '+' || it == '.' || it == ',' }
                        input.replace(',', '.')
                            .toDoubleOrNull()
                            ?.takeIf { it in -10.0..10.0 }
                            ?.let { draftMs = (it * 1_000.0).roundToLong() }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(skinShape(14.dp))
                        .background(TextPrimary.copy(alpha = 0.07f))
                        .skinPanel(skinShape(14.dp))
                        .padding(horizontal = 8.dp, vertical = 14.dp),
                    singleLine = true,
                    textStyle = TextStyle(
                        color = TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    ),
                    cursorBrush = SolidColor(Accent),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { applyInput() }),
                    decorationBox = { innerTextField ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            innerTextField()
                            Spacer(Modifier.width(4.dp))
                            Text("s", color = TextSecondary, fontSize = 13.sp)
                        }
                    }
                )
                Spacer(Modifier.width(12.dp))
                OffsetStepButton(skinIcon(Icons.Filled.Remove), stringResource(R.string.video_offset_decrease)) {
                    updateDraft(draftMs - VIDEO_OFFSET_STEP_MS)
                }
            }

            Spacer(Modifier.height(18.dp))

            Slider(
                value = draftMs.toFloat(),
                onValueChange = { updateDraft(it.roundToLong()) },
                valueRange = -MAX_VIDEO_OFFSET_MS.toFloat()..MAX_VIDEO_OFFSET_MS.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = Accent,
                    activeTrackColor = Accent,
                    inactiveTrackColor = TextSecondary.copy(alpha = 0.35f)
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("−10 s", color = TextSecondary, fontSize = 11.sp)
                Text("0 s", color = TextSecondary, fontSize = 11.sp)
                Text("+10 s", color = TextSecondary, fontSize = 11.sp)
            }

            Spacer(Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.video_offset_reset),
                    color = TextSecondary,
                    modifier = Modifier
                        .clip(skinShape(12.dp))
                        .clickable { updateDraft(0L) }
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = stringResource(R.string.action_cancel),
                    color = TextSecondary,
                    modifier = Modifier
                        .clip(skinShape(12.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                )
                Text(
                    text = stringResource(R.string.video_offset_apply),
                    color = Accent,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(skinShape(12.dp))
                        .clickable {
                            applyInput()
                            onApply(draftMs.coerceIn(-MAX_VIDEO_OFFSET_MS, MAX_VIDEO_OFFSET_MS))
                        }
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                )
            }
        }
    }
}

@Composable
private fun OffsetStepButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(48.dp)
            .height(52.dp)
            .clip(skinShape(14.dp))
            .background(TextPrimary.copy(alpha = 0.07f))
            .skinPanel(skinShape(14.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = TextPrimary,
            modifier = Modifier.padding(1.dp)
        )
    }
}

private fun formatOffsetInput(offsetMs: Long): String =
    String.format(Locale.ROOT, "%.3f", offsetMs / 1_000.0)
