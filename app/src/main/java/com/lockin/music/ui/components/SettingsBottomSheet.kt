package com.lockin.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lockin.music.BuildConfig

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    eqPresetName: String,
    crossfadeSeconds: Int,
    accentColor: Color,
    onOpenLibrary: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onPickFile: () -> Unit,
    onRescan: () -> Unit,
    onCheckUpdates: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0C101A),
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Настройки",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            SettingsRow(
                icon = Icons.Rounded.Folder,
                title = "Папки и библиотека",
                subtitle = "Треки, папки и избранное",
                accentColor = accentColor,
                onClick = {
                    onDismiss()
                    onOpenLibrary()
                }
            )

            SettingsRow(
                icon = Icons.Rounded.Equalizer,
                title = "Эквалайзер и Crossfade",
                subtitle = "$eqPresetName • Crossfade ${if (crossfadeSeconds > 0) "${crossfadeSeconds}s" else "Off"}",
                accentColor = accentColor,
                onClick = {
                    onDismiss()
                    onOpenEqualizer()
                }
            )

            SettingsRow(
                icon = Icons.Rounded.FolderOpen,
                title = "Открыть аудиофайл",
                subtitle = "OPUS, WEBM, FLAC, MP3, WAV",
                accentColor = accentColor,
                onClick = {
                    onDismiss()
                    onPickFile()
                }
            )

            SettingsRow(
                icon = Icons.Rounded.Refresh,
                title = "Пересканировать библиотеку",
                subtitle = "Обновить список треков и альбомов",
                accentColor = accentColor,
                onClick = {
                    onDismiss()
                    onRescan()
                }
            )

            SettingsRow(
                icon = Icons.Rounded.SystemUpdate,
                title = "Проверить обновления",
                subtitle = "GitHub • v${BuildConfig.VERSION_NAME}",
                accentColor = accentColor,
                onClick = {
                    onDismiss()
                    onCheckUpdates()
                }
            )
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accentColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.56f),
                fontSize = 12.sp
            )
        }
    }
}
