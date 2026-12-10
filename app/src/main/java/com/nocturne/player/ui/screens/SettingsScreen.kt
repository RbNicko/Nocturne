package com.nocturne.player.ui.screens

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import com.nocturne.player.ui.theme.*
import kotlin.math.roundToInt
import com.nocturne.player.lyrics.animation.LyricsAnimationSettings

private enum class SettingsMenu(
    val title: String,
    val subtitle: String,
    val icon: ImageVector
) {
    LIBRARY("Librería y Organización", "Carpetas y contenido de tu biblioteca", Icons.Filled.Folder),
    PLAYBACK("Reproducción", "Letras y opciones del reproductor", Icons.Filled.FormatQuote),
    APPEARANCE("Apariencia y Comportamiento", "Personaliza la experiencia", Icons.Filled.Palette),
    STORAGE("Almacenamiento y Caché", "Espacio y datos temporales", Icons.Filled.Storage)
}

@Composable
fun SettingsScreen(
    excludedFoldersCount: Int,
    onOpenExcludedFolders: () -> Unit,
    onlineLyricsEnabled: Boolean,
    onOnlineLyricsChange: (Boolean) -> Unit,
    miniLyricsPreviewEnabled: Boolean,
    onMiniLyricsPreviewChange: (Boolean) -> Unit,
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
                text = "AJUSTES",
                color = TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (selectedMenu == null) {
                Text(
                    text = "Tu espacio.",
                    color = TextPrimary,
                    fontSize = 29.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(28.dp))

                val menus = SettingsMenu.values()
                menus.forEachIndexed { index, menu ->
                    SettingsItem(
                        icon = menu.icon,
                        title = menu.title,
                        subtitle = menu.subtitle,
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
                            contentDescription = "Volver a Ajustes",
                            tint = TextPrimary
                        )
                    }

                    Text(
                        text = selectedMenu!!.title,
                        color = TextPrimary,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                when (selectedMenu) {
                    SettingsMenu.LIBRARY -> SettingsItem(
                        icon = Icons.Filled.Folder,
                        title = "Carpetas excluidas",
                        subtitle = when (excludedFoldersCount) {
                            0 -> "Ninguna"
                            1 -> "1 carpeta"
                            else -> "$excludedFoldersCount carpetas"
                        },
                        onClick = onOpenExcludedFolders
                    )

                    SettingsMenu.PLAYBACK -> Column {
                        SettingsSectionTitle("LETRAS")
                        Spacer(modifier = Modifier.height(12.dp))
                        SettingsSwitchItem(
                            icon = Icons.Filled.FormatQuote,
                            title = "Letras en línea",
                            subtitle = "Si la canción no trae letra, buscarla en internet " +
                                "(LRCLIB). Se envía el título, artista y duración.",
                            checked = onlineLyricsEnabled,
                            onCheckedChange = onOnlineLyricsChange
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        SettingsSwitchItem(
                            icon = Icons.Filled.FormatQuote,
                            title = "Mini visualizador de letras",
                            subtitle = "Muestra la línea actual encima del título de la canción.",
                            checked = miniLyricsPreviewEnabled,
                            onCheckedChange = onMiniLyricsPreviewChange
                        )
                        Spacer(modifier = Modifier.height(24.dp))

                        SettingsSectionTitle("ANIMACIONES")
                        Spacer(modifier = Modifier.height(12.dp))

                        SettingsSwitchItem(
                            icon = Icons.Filled.FormatQuote,
                            title = "Animaciones de letras",
                            subtitle = "Activa las transiciones animadas al cambiar de línea.",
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
                            title = "Reducir movimiento",
                            subtitle = "Reduce los efectos y las transiciones para priorizar el rendimiento.",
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
                            title = "Letras y más letras?!",
                            subtitle = "Por que nunca es suficiente animación en mis letras. Activa los efectos especiales.",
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

                        SettingsSectionTitle("EFECTOS VISUALES")
                        Spacer(modifier = Modifier.height(12.dp))

                        val individualEffectsEnabled =
                            lyricsAnimationSettings.animationsEnabled &&
                            !lyricsAnimationSettings.reduceMotion

                        SettingsSwitchItem(
                            icon = Icons.Filled.FormatQuote,
                            title = "Opacidad de líneas",
                            subtitle = "Atenúa las líneas que están alejadas de la canción actual.",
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
                            title = "Desenfoque de líneas",
                            subtitle = "Aplica desenfoque progresivo a las líneas secundarias.",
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
                            title = "Desplazamiento de líneas",
                            subtitle = "Desplaza ligeramente la línea activa durante su transición.",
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
                            title = "Escala de línea activa",
                            subtitle = "Resalta la línea actual mediante un ligero aumento de tamaño.",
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
                            title = "Glow por palabra",
                            subtitle = "Resalta las palabras conforme se cantan.",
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

                    SettingsMenu.APPEARANCE -> SettingsItem(
                        icon = SettingsMenu.APPEARANCE.icon,
                        title = "Paleta de colores",
                        subtitle = "Cambia el color principal de la aplicación",
                        onClick = { showAccentColorDialog = true }
                    )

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
            text = "Espacio utilizado",
            color = TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "La barra representa el almacenamiento total del dispositivo. El espacio restante aparece en gris.",
            color = TextSecondary,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Total: ${formatStorageBytes(totalBytes)}",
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
            label = "Biblioteca de música",
            bytes = safeLibraryBytes,
            percent = libraryPercent,
            color = Accent
        )
        Spacer(modifier = Modifier.height(14.dp))
        StorageUsageLegend(
            label = "Caché de la aplicación",
            bytes = safeCacheBytes,
            percent = cachePercent,
            color = SecondaryAccent.copy(alpha = 0.58f)
        )
        Spacer(modifier = Modifier.height(14.dp))
        StorageUsageLegend(
            label = "Resto del almacenamiento",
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
