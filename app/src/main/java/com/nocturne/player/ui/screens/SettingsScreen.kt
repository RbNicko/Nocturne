package com.nocturne.player.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import com.nocturne.player.R
import com.nocturne.player.ui.theme.*
import kotlin.math.roundToInt
import com.nocturne.player.lyrics.animation.LyricsAnimationSettings

private enum class SettingsMenu(
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val icon: ImageVector
) {
    LIBRARY(R.string.settings_library_title, R.string.settings_library_subtitle, Icons.Filled.Folder),
    PLAYBACK(R.string.settings_playback_title, R.string.settings_playback_subtitle, Icons.Filled.FormatQuote),
    APPEARANCE(R.string.settings_appearance_title, R.string.settings_appearance_subtitle, Icons.Filled.Palette),
    STORAGE(R.string.settings_storage_title, R.string.settings_storage_subtitle, Icons.Filled.Storage)
}

@Composable
fun SettingsScreen(
    excludedFoldersCount: Int,
    onOpenExcludedFolders: () -> Unit,
    onlineLyricsEnabled: Boolean,
    onOnlineLyricsChange: (Boolean) -> Unit,
    miniLyricsPreviewEnabled: Boolean,
    onMiniLyricsPreviewChange: (Boolean) -> Unit,
    miniPlayerEffect: String,
    onMiniPlayerEffectChange: (String) -> Unit,
    lyricsAnimationSettings: LyricsAnimationSettings,
    onLyricsAnimationSettingsChange: (LyricsAnimationSettings) -> Unit,
    accentColorArgb: Int,
    onAccentColorChange: (Int) -> Unit,
    secondaryAccentColorArgb: Int,
    onSecondaryAccentColorChange: (Int) -> Unit,
    musicLibrarySizeBytes: Long,
    appCacheSizeBytes: Long,
    totalDeviceStorageBytes: Long,
    modifier: Modifier = Modifier
) {
    var selectedMenu by remember { mutableStateOf<SettingsMenu?>(null) }
    var showAccentColorDialog by remember { mutableStateOf(false) }
    var showMiniPlayerEffectDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = selectedMenu != null) {
        selectedMenu = null
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp),
        contentPadding = PaddingValues(top = 28.dp, bottom = 28.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.settings_title),
                color = TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (selectedMenu == null) {
                Text(
                    text = stringResource(R.string.settings_subtitle),
                    color = TextPrimary,
                    fontSize = 29.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(28.dp))

                val menus = SettingsMenu.values()
                menus.forEachIndexed { index, menu ->
                    SettingsItem(
                        icon = menu.icon,
                        title = stringResource(menu.titleRes),
                        subtitle = stringResource(menu.subtitleRes),
                        onClick = { selectedMenu = menu }
                    )
                    if (index != menus.lastIndex) {
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { selectedMenu = null }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.settings_back),
                            tint = TextPrimary
                        )
                    }

                    Text(
                        text = stringResource(selectedMenu!!.titleRes),
                        color = TextPrimary,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                when (selectedMenu) {
                    SettingsMenu.LIBRARY -> SettingsItem(
                        icon = Icons.Filled.Folder,
                        title = stringResource(R.string.settings_excluded_folders),
                        subtitle = when (excludedFoldersCount) {
                            0 -> stringResource(R.string.settings_folders_none)
                            1 -> stringResource(R.string.settings_folder_count, 1)
                            else -> stringResource(R.string.settings_folder_count, excludedFoldersCount)
                        },
                        onClick = onOpenExcludedFolders
                    )

                    SettingsMenu.PLAYBACK -> Column {
                        SettingsSectionTitle(stringResource(R.string.settings_section_lyrics))
                        Spacer(modifier = Modifier.height(12.dp))
                        SettingsSwitchItem(
                            icon = Icons.Filled.FormatQuote,
                            title = stringResource(R.string.settings_online_lyrics_title),
                            subtitle = stringResource(R.string.settings_online_lyrics_subtitle),
                            checked = onlineLyricsEnabled,
                            onCheckedChange = onOnlineLyricsChange
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        SettingsSwitchItem(
                            icon = Icons.Filled.FormatQuote,
                            title = stringResource(R.string.settings_mini_lyrics_title),
                            subtitle = stringResource(R.string.settings_mini_lyrics_subtitle),
                            checked = miniLyricsPreviewEnabled,
                            onCheckedChange = onMiniLyricsPreviewChange
                        )
                        Spacer(modifier = Modifier.height(24.dp))

                        SettingsSectionTitle(stringResource(R.string.settings_section_animations))
                        Spacer(modifier = Modifier.height(12.dp))

                        SettingsSwitchItem(
                            icon = Icons.Filled.FormatQuote,
                            title = stringResource(R.string.settings_lyrics_animations_title),
                            subtitle = stringResource(R.string.settings_lyrics_animations_subtitle),
                            checked = lyricsAnimationSettings.animationsEnabled,
                            onCheckedChange = {
                                onLyricsAnimationSettingsChange(
                                    lyricsAnimationSettings.copy(
                                        animationsEnabled = it
                                    )
                                )
                            }
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        SettingsSwitchItem(
                            icon = Icons.Filled.FormatQuote,
                            title = stringResource(R.string.settings_reduce_motion_title),
                            subtitle = stringResource(R.string.settings_reduce_motion_subtitle),
                            checked = lyricsAnimationSettings.reduceMotion,
                            onCheckedChange = {
                                onLyricsAnimationSettingsChange(
                                    lyricsAnimationSettings.copy(
                                        reduceMotion = it
                                    )
                                )
                            }
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        SettingsSwitchItem(
                            icon = Icons.Filled.FormatQuote,
                            title = stringResource(R.string.settings_special_effects_title),
                            subtitle = stringResource(R.string.settings_special_effects_subtitle),
                            checked = lyricsAnimationSettings.specialEffectsEnabled,
                            onCheckedChange = {
                                onLyricsAnimationSettingsChange(
                                    lyricsAnimationSettings.copy(
                                        specialEffectsEnabled = it
                                    )
                                )
                            }
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        SettingsSectionTitle(stringResource(R.string.settings_section_visual_effects))
                        Spacer(modifier = Modifier.height(12.dp))

                        val individualEffectsEnabled =
                            lyricsAnimationSettings.animationsEnabled &&
                            !lyricsAnimationSettings.reduceMotion

                        SettingsSwitchItem(
                            icon = Icons.Filled.FormatQuote,
                            title = stringResource(R.string.settings_line_opacity_title),
                            subtitle = stringResource(R.string.settings_line_opacity_subtitle),
                            checked = lyricsAnimationSettings.lineOpacityEnabled,
                            onCheckedChange = {
                                onLyricsAnimationSettingsChange(
                                    lyricsAnimationSettings.copy(
                                        lineOpacityEnabled = it
                                    )
                                )
                            }
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        SettingsSwitchItem(
                            icon = Icons.Filled.FormatQuote,
                            title = stringResource(R.string.settings_line_blur_title),
                            subtitle = stringResource(R.string.settings_line_blur_subtitle),
                            checked = lyricsAnimationSettings.lineBlurEnabled,
                            onCheckedChange = {
                                onLyricsAnimationSettingsChange(
                                    lyricsAnimationSettings.copy(
                                        lineBlurEnabled = it
                                    )
                                )
                            }
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        SettingsSwitchItem(
                            icon = Icons.Filled.FormatQuote,
                            title = stringResource(R.string.settings_line_translation_title),
                            subtitle = stringResource(R.string.settings_line_translation_subtitle),
                            checked = lyricsAnimationSettings.lineTranslationEnabled,
                            onCheckedChange = {
                                onLyricsAnimationSettingsChange(
                                    lyricsAnimationSettings.copy(
                                        lineTranslationEnabled = it
                                    )
                                )
                            }
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        SettingsSwitchItem(
                            icon = Icons.Filled.FormatQuote,
                            title = stringResource(R.string.settings_line_scale_title),
                            subtitle = stringResource(R.string.settings_line_scale_subtitle),
                            checked = lyricsAnimationSettings.lineScaleEnabled,
                            onCheckedChange = {
                                onLyricsAnimationSettingsChange(
                                    lyricsAnimationSettings.copy(
                                        lineScaleEnabled = it
                                    )
                                )
                            }
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        SettingsSwitchItem(
                            icon = Icons.Filled.FormatQuote,
                            title = stringResource(R.string.settings_word_glow_title),
                            subtitle = stringResource(R.string.settings_word_glow_subtitle),
                            checked = lyricsAnimationSettings.wordGlowEnabled,
                            onCheckedChange = {
                                onLyricsAnimationSettingsChange(
                                    lyricsAnimationSettings.copy(
                                        wordGlowEnabled = it
                                    )
                                )
                            }
                        )
                    }

            SettingsMenu.APPEARANCE -> {
                Column {
                    SettingsItem(
                        icon = SettingsMenu.APPEARANCE.icon,
                        title = stringResource(R.string.settings_color_palette_title),
                        subtitle = stringResource(R.string.settings_color_palette_subtitle),
                        onClick = { showAccentColorDialog = true }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    SettingsItem(
                        icon = Icons.Filled.Palette,
                        title = stringResource(R.string.settings_miniplayer_effects_title),
                        subtitle = stringResource(
                            R.string.settings_miniplayer_effects_current,
                            miniPlayerEffectLabel(miniPlayerEffect)
                        ),
                        onClick = { showMiniPlayerEffectDialog = true }
                    )
                }
            }

                    SettingsMenu.STORAGE -> StorageUsageSection(
                        musicLibraryBytes = musicLibrarySizeBytes,
                        appCacheBytes = appCacheSizeBytes,
                        deviceStorageBytes = totalDeviceStorageBytes
                    )

                    null -> Unit
                }
            }
        }
    }

    if (showAccentColorDialog) {
        AccentColorDialog(
            initialPrimaryColorArgb = accentColorArgb,
            initialSecondaryColorArgb = secondaryAccentColorArgb,
            onDismiss = { showAccentColorDialog = false },
            onPrimaryConfirm = onAccentColorChange,
            onSecondaryConfirm = { colorArgb ->
                onSecondaryAccentColorChange(colorArgb)
                showAccentColorDialog = false
            }
        )
    }

        if (showMiniPlayerEffectDialog) {
        MiniPlayerEffectDialog(
            selectedEffect = miniPlayerEffect,
            onSelect = onMiniPlayerEffectChange,
            onDismiss = { showMiniPlayerEffectDialog = false }
        )
    }
}

@Composable
private fun MiniPlayerEffectDialog(
    selectedEffect: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val effects = listOf(
        "NONE" to stringResource(R.string.effect_none),
        "WAVE" to stringResource(R.string.effect_wave),
        "GLOW_WAVE" to stringResource(R.string.effect_glow_wave),
        "PARTICLE_WAVE" to stringResource(R.string.effect_particle_wave),
        "RAIN" to stringResource(R.string.effect_rain)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(R.string.settings_miniplayer_effects_title))
        },
        text = {
            Column {
                effects.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelect(value)
                                onDismiss()
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedEffect == value,
                            onClick = {
                                onSelect(value)
                                onDismiss()
                            }
                        )

                        Text(
                            text = label,
                            color = TextPrimary,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        },
        containerColor = SurfaceDark
    )
}

@Composable
private fun miniPlayerEffectLabel(effect: String): String =
    when (effect) {
        "WAVE" -> stringResource(R.string.effect_wave)
        "GLOW_WAVE" -> stringResource(R.string.effect_glow_wave)
        "PARTICLE_WAVE" -> stringResource(R.string.effect_particle_wave)
        "RAIN" -> stringResource(R.string.effect_rain)
        else -> stringResource(R.string.effect_none)
    }

@Composable
private fun SettingsSectionTitle(text: String) {
    Text(
        text = text,
        color = TextSecondary,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 2.sp
    )
}

@Composable
private fun SettingsItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SurfaceDark)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Accent,
            modifier = Modifier.size(24.dp)
        )

        Spacer(modifier = Modifier.width(14.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )

            Text(
                text = subtitle,
                color = TextSecondary,
                fontSize = 12.sp
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = TextSecondary
        )
    }
}

@Composable
private fun SettingsSwitchItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SurfaceDark)
            .clickable { onCheckedChange(!checked) }
            .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Accent,
            modifier = Modifier.size(24.dp)
        )

        Spacer(modifier = Modifier.width(14.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )

            Text(
                text = subtitle,
                color = TextSecondary,
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Accent
            )
        )
    }
}

@Composable
private fun StorageUsageSection(
    musicLibraryBytes: Long,
    appCacheBytes: Long,
    deviceStorageBytes: Long
) {
    val safeLibraryBytes = musicLibraryBytes.coerceAtLeast(0L)
    val safeCacheBytes = appCacheBytes.coerceAtLeast(0L)
    val totalBytes = deviceStorageBytes.coerceAtLeast(0L)
    val rawLibraryFraction = if (totalBytes > 0L) {
        (safeLibraryBytes.toDouble() / totalBytes).coerceIn(0.0, 1.0)
    } else 0.0
    val rawCacheFraction = if (totalBytes > 0L) {
        (safeCacheBytes.toDouble() / totalBytes).coerceIn(0.0, 1.0)
    } else 0.0
    val rawUsedFraction = rawLibraryFraction + rawCacheFraction
    val scale = if (rawUsedFraction > 1.0) 1.0 / rawUsedFraction else 1.0
    val libraryFraction = (rawLibraryFraction * scale).toFloat()
    val cacheFraction = (rawCacheFraction * scale).toFloat()
    val remainingFraction = (1f - libraryFraction - cacheFraction).coerceAtLeast(0f)

    val libraryPercent = (libraryFraction * 100).roundToInt().coerceIn(0, 100)
    val cachePercent = (cacheFraction * 100).roundToInt().coerceIn(0, 100 - libraryPercent)
    val remainingPercent = 100 - libraryPercent - cachePercent
    val remainingBytes = (totalBytes - safeLibraryBytes - safeCacheBytes).coerceAtLeast(0L)

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.settings_storage_used),
            color = TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.settings_storage_bar_description),
            color = TextSecondary,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.settings_storage_total, formatStorageBytes(totalBytes)),
            color = TextSecondary,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
        ) {
            if (libraryFraction > 0f) {
                Box(
                    modifier = Modifier
                        .weight(libraryFraction)
                        .fillMaxHeight()
                        .background(Accent)
                )
            }
            if (cacheFraction > 0f) {
                Box(
                    modifier = Modifier
                        .weight(cacheFraction)
                        .fillMaxHeight()
                        .background(SecondaryAccent.copy(alpha = 0.58f))
                )
            }
            if (remainingFraction > 0f) {
                Box(
                    modifier = Modifier
                        .weight(remainingFraction)
                        .fillMaxHeight()
                        .background(Color(0xFF59595F))
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        StorageUsageLegend(
            label = stringResource(R.string.settings_storage_library),
            bytes = safeLibraryBytes,
            percent = libraryPercent,
            color = Accent
        )
        Spacer(modifier = Modifier.height(14.dp))
        StorageUsageLegend(
            label = stringResource(R.string.settings_storage_cache),
            bytes = safeCacheBytes,
            percent = cachePercent,
            color = SecondaryAccent.copy(alpha = 0.58f)
        )
        Spacer(modifier = Modifier.height(14.dp))
        StorageUsageLegend(
            label = stringResource(R.string.settings_storage_rest),
            bytes = remainingBytes,
            percent = remainingPercent,
            color = Color(0xFF59595F)
        )
    }
}

@Composable
private fun StorageUsageLegend(
    label: String,
    bytes: Long,
    percent: Int,
    color: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, color = TextPrimary, fontSize = 13.sp)
            Text(formatStorageBytes(bytes), color = TextSecondary, fontSize = 11.sp)
        }
        Text("$percent%", color = TextSecondary, fontSize = 12.sp)
    }
}

private fun formatStorageBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val units = listOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unitIndex = -1
    while (value >= 1024 && unitIndex < units.lastIndex) {
        value /= 1024
        unitIndex++
    }
    return "%.1f %s".format(value, units[unitIndex])
}
