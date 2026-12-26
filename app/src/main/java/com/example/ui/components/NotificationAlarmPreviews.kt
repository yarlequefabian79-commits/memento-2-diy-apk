package com.example.ui.components

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessAlarm
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.alarm.AlarmScheduler
import com.example.ui.theme.MementoColors

private val NotifBlackBg = Color(0xFF0D0D10)
private val NotifRedAccent = Color(0xFFEF233C)
private val NotifRedLabel = Color(0xFFFF4D5E)
private val NotifGrayBody = Color(0xFFC4C4CE)

@Composable
fun NotificationAndAlarmPreviewSection(
    alarmSoundTitle: String,
    hasNotificationPermission: Boolean,
    previewFeedbackMessage: String? = null,
    onSendPreviewTaskNotification: () -> Unit,
    onSendPreviewAlarmNotification: () -> Unit,
    onOpenAlarmDialogPreview: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MementoColors
    val context = LocalContext.current
    val openSystemNotificationSettings = {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.cardGlass,
        border = BorderStroke(1.dp, colors.cardBorder),
        shadowElevation = if (colors.isDark) 0.dp else 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_preview_section")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Así se ven tus avisos",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.inkPrimary
                )
                Text(
                    text = "Vista previa en negro y rojo igual al diseño de Memento.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
            }

            // 1. Task Notification Preview Card (Black & Red)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = null,
                    tint = NotifRedAccent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Notificación de tarea",
                    style = MaterialTheme.typography.labelLarge,
                    color = NotifRedLabel
                )
            }

            AndroidStyleNotificationCard(
                headerLabel = "MEMENTO · RECORDATORIO",
                title = AlarmScheduler.SPOILER_MESSAGE,
                body = "Revisar apuntes de clase · Vence: 18-12-2026 · 6:30 p. m.",
                actions = emptyList(),
                stripeWidth = 4.dp,
                borderColor = NotifRedAccent.copy(alpha = 0.5f),
                testTag = "preview_task_notification_card"
            )

            OutlinedButton(
                onClick = {
                    if (hasNotificationPermission) {
                        onSendPreviewTaskNotification()
                    } else {
                        onRequestNotificationPermission()
                        onSendPreviewTaskNotification()
                    }
                },
                border = BorderStroke(1.dp, NotifRedAccent.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_preview_notif_btn")
            ) {
                Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = null,
                    tint = NotifRedLabel,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (hasNotificationPermission) "Enviar notificación de prueba" else "Permitir notificaciones para probar",
                    color = NotifRedLabel
                )
            }

            HorizontalDivider(thickness = 1.dp, color = colors.divider)

            // 2. Alarm Notification + Dialog Preview (Black & Red)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AccessAlarm,
                    contentDescription = null,
                    tint = NotifRedAccent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Alarma prioritaria",
                    style = MaterialTheme.typography.labelLarge,
                    color = NotifRedLabel
                )
            }

            AndroidStyleNotificationCard(
                headerLabel = "MEMENTO · ALARMA",
                title = "Alarma: Despertar y repasar",
                body = "Tono: ${alarmSoundTitle.ifBlank { "Pulso Memento" }} · Vista previa con vibración",
                actions = listOf("Posponer 10 min", "Detener alarma"),
                stripeWidth = 5.dp,
                borderColor = NotifRedAccent,
                testTag = "preview_alarm_notification_card"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenAlarmDialogPreview,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NotifRedAccent,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_preview_alarm_dialog_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Ver alarma",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = {
                        if (hasNotificationPermission) {
                            onSendPreviewAlarmNotification()
                        } else {
                            onRequestNotificationPermission()
                            onSendPreviewAlarmNotification()
                        }
                    },
                    border = BorderStroke(1.dp, NotifRedAccent.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_preview_alarm_notif_btn")
                ) {
                    Text(
                        text = "Probar real",
                        color = NotifRedLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!hasNotificationPermission) {
                OutlinedButton(
                    onClick = { openSystemNotificationSettings() },
                    border = BorderStroke(1.dp, colors.amberBorder),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_open_system_notif_btn")
                ) {
                    Text(
                        text = "Abrir ajustes de notificaciones del teléfono",
                        color = colors.amberText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!previewFeedbackMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.amberTint,
                    border = BorderStroke(1.dp, colors.amberBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_preview_feedback")
                ) {
                    Text(
                        text = previewFeedbackMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AndroidStyleNotificationCard(
    headerLabel: String,
    title: String,
    body: String,
    actions: List<String>,
    stripeWidth: androidx.compose.ui.unit.Dp,
    borderColor: Color,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = NotifBlackBg,
        border = BorderStroke(1.2.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(stripeWidth)
                    .fillMaxHeight()
                    .background(NotifRedAccent)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_pitagoras_logo),
                        contentDescription = "Icono de Memento",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                    )
                    Text(
                        text = headerLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        color = NotifRedLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = NotifGrayBody
                )
                if (actions.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        actions.forEachIndexed { index, actionLabel ->
                            Text(
                                text = actionLabel,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (index == actions.lastIndex) NotifRedLabel else Color.White.copy(alpha = 0.82f)
                            )
                        }
                    }
                }
            }
        }
    }
}
