package com.lockin.music.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.lockin.music.update.ReleaseInfo

@Composable
fun UpdateDialog(
    release: ReleaseInfo,
    downloadProgress: Float?,
    accentColor: Color,
    onInstallClick: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = { if (downloadProgress == null) onDismiss() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(shape = RoundedCornerShape(28.dp), alpha = 0.90f)
                .padding(22.dp)
        ) {
            Text(
                text = "Доступно обновление",
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${release.title} (${release.version})",
                color = accentColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = release.notes,
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 13.sp,
                maxLines = 6,
                overflow = TextOverflow.Ellipsis
            )

            if (downloadProgress != null) {
                Spacer(modifier = Modifier.height(16.dp))
                LinearProgressIndicator(
                    progress = { downloadProgress },
                    color = accentColor,
                    trackColor = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Загрузка: ${(downloadProgress * 100).toInt()}%",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 12.sp
                )
            } else {
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Позже", color = Color.White)
                    }
                    Button(
                        onClick = onInstallClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = Color(0xFF070A12)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.3f)
                    ) {
                        Text("Обновить", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
