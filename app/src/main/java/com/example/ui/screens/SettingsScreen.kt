package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AgendaItemEntity
import com.example.data.model.AlertMode
import com.example.ui.components.AlarmSoundPickerDialog
import com.example.ui.components.FocusedAlarmAlertDialog
import com.example.ui.components.NotificationAndAlarmPreviewSection
import com.example.ui.state.AgendaUiState
import com.example.ui.theme.MementoColors
import com.example.ui.theme.ThemeMode

private data class HelpFaqItem(
    val question: String,
    val answer: String
)

private val MEMENTO_FAQS = listOf(
    HelpFaqItem(
        question = "¿Cómo funcionan los modos del Check list?",
        answer = "Creativo (azul) permite cambios ilimitados. Supervivencia (verde) permite solo 1 cambio en total (después queda bloqueada). Hardcore (rojo) permite 0 cambios una vez creada: no se puede editar ni borrar, solo marcar como realizada antes de vencer."
    ),
    HelpFaqItem(
        question = "¿Por qué solo salen tareas pendientes y para qué sirve Vaciar?",
        answer = "En cada Check list ves únicamente tus actividades pendientes para mantener el enfoque. Las tareas completadas se contabilizan arriba y el botón «Vaciar» limpia definitivamente las ya realizadas en la sección actual."
    ),
    HelpFaqItem(
        question = "¿Cómo se ven mis actividades en el Calendario?",
        answer = "El Calendario muestra solo tus tareas pendientes del Check list rodeando los días con anillos de color (azul Creativo, verde Supervivencia, rojo Hardcore) y marcando el día de hoy con un círculo de contraste. Las alarmas se quedan únicamente en Reloj."
    ),
    HelpFaqItem(
        question = "¿Qué hora y sonidos usa Memento?",
        answer = "Toda la app funciona con la hora oficial de Lima, Perú (UTC-5, formato 12h) y envía avisos locales «¡Spoiler: vas tarde!» 2 días y 4 horas antes de vencer. Incluye 4 tonos de alarma: Pulso Memento, Amanecer Cristal, Alerta Radar y Campana Zen."
    )
)

@Composable
fun SettingsScreen(
    uiState: AgendaUiState,
    snackbarHostState: SnackbarHostState,
    onClose: () -> Unit,
    onUpdateUserName: (String) -> Unit,
    onUpdateDefaultAlarmSound: (uri: String, title: String) -> Unit,
    onSendPreviewTaskNotification: () -> Unit,
    onSendPreviewAlarmNotification: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onChangeThemeMode: (ThemeMode) -> Unit,
    onReplayGuide: () -> Unit,
    onReplaySplash: () -> Unit = {},
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    val colors = MementoColors
    var nameInput by rememberSaveable(uiState.userName) { mutableStateOf(uiState.userName) }
    var showSoundPicker by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showAlarmDialogPreview by remember { mutableStateOf(false) }
    var expandedFaqIndex by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        snackbarHostState.currentSnackbarData?.dismiss()
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        color = colors.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar for Settings
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colors.topBar
            ) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("settings_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Volver",
                                tint = colors.inkPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Configuración",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.inkPrimary
                        )
                    }
                    HorizontalDivider(thickness = 1.5.dp, color = colors.redPrimary.copy(alpha = 0.78f))
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                        .testTag("settings_list"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. User Profile & Change Name
                    item(key = "settings_profile") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.cardGlass,
                            border = BorderStroke(1.dp, colors.cardBorder),
                            shadowElevation = if (colors.isDark) 0.dp else 3.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_pitagoras_logo),
                                        contentDescription = "Logo de Memento",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = uiState.userName.ifBlank { "Usuario de Memento" },
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.inkPrimary
                                        )
                                        Text(
                                            text = "Cambiar nombre del usuario",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.muted
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Filled.Person,
                                        contentDescription = null,
                                        tint = colors.amberAccent
                                    )
                                }

                                OutlinedTextField(
                                    value = nameInput,
                                    onValueChange = { nameInput = it },
                                    label = { Text("Nombre de usuario") },
                                    placeholder = { Text("Escribe tu nombre") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = colors.redPrimary,
                                        unfocusedBorderColor = colors.cardBorder,
                                        focusedTextColor = colors.inkPrimary,
                                        unfocusedTextColor = colors.inkPrimary,
                                        focusedLabelColor = colors.redBright,
                                        unfocusedLabelColor = colors.muted
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_name_input")
                                )

                                Button(
                                    onClick = { onUpdateUserName(nameInput) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.redPrimary,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_save_name_btn")
                                ) {
                                    Text("Guardar nombre")
                                }
                            }
                        }
                    }

                    // 1b. Appearance (Dark / Light / System)
                    item(key = "settings_theme_mode") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.cardGlass,
                            border = BorderStroke(1.dp, colors.cardBorder),
                            shadowElevation = if (colors.isDark) 0.dp else 3.dp,
                            modifier = Modifier.testTag("settings_theme_section")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = colors.redTint,
                                        border = BorderStroke(1.dp, colors.redBorder),
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (colors.isDark) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                                                contentDescription = null,
                                                tint = colors.redBright,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Apariencia",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.inkPrimary
                                        )
                                        Text(
                                            text = "Elige modo oscuro, claro o sigue el sistema.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.muted
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ThemeMode.entries.forEach { mode ->
                                        val selected = uiState.themeMode == mode
                                        val icon = when (mode) {
                                            ThemeMode.DARK -> Icons.Outlined.DarkMode
                                            ThemeMode.LIGHT -> Icons.Outlined.LightMode
                                            ThemeMode.SYSTEM -> Icons.Outlined.SettingsBrightness
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) colors.redPrimary else colors.cardSoft,
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) colors.redPrimary else colors.cardBorder
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { onChangeThemeMode(mode) }
                                                .testTag("settings_theme_${mode.name.lowercase()}")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = mode.label,
                                                    tint = if (selected) Color.White else colors.inkPrimary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = mode.label,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                                    ),
                                                    color = if (selected) Color.White else colors.inkPrimary,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Notification & Alarm Preview Section
                    item(key = "settings_previews") {
                        NotificationAndAlarmPreviewSection(
                            alarmSoundTitle = uiState.defaultAlarmSoundTitle,
                            hasNotificationPermission = uiState.hasNotificationPermission,
                            previewFeedbackMessage = uiState.previewFeedbackMessage,
                            onSendPreviewTaskNotification = onSendPreviewTaskNotification,
                            onSendPreviewAlarmNotification = onSendPreviewAlarmNotification,
                            onOpenAlarmDialogPreview = { showAlarmDialogPreview = true },
                            onRequestNotificationPermission = onRequestNotificationPermission
                        )
                    }

                    // 4. Alarm Sound Settings
                    item(key = "settings_alarm_sound") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.cardGlass,
                            border = BorderStroke(1.dp, colors.cardBorder),
                            shadowElevation = if (colors.isDark) 0.dp else 3.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.redTint,
                                    border = BorderStroke(1.dp, colors.redBorder),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.MusicNote,
                                            contentDescription = null,
                                            tint = colors.redBright,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Sonido de alarmas",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.inkPrimary
                                    )
                                    Text(
                                        text = uiState.defaultAlarmSoundTitle.ifBlank { "Pulso Memento" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.amberText
                                    )
                                }
                                OutlinedButton(
                                    onClick = { showSoundPicker = true },
                                    border = BorderStroke(1.dp, colors.amberBorder),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("settings_alarm_sound_btn")
                                ) {
                                    Text("Cambiar", color = colors.amberText)
                                }
                            }
                        }
                    }

                    // 5. Help & Doubts ("¿Tienes dudas?")
                    item(key = "settings_help") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.cardGlass,
                            border = BorderStroke(1.dp, colors.cardBorder),
                            shadowElevation = if (colors.isDark) 0.dp else 3.dp,
                            modifier = Modifier.testTag("settings_help_section")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                        contentDescription = null,
                                        tint = colors.amberAccent
                                    )
                                    Text(
                                        text = "¿Tienes dudas?",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.inkPrimary
                                    )
                                }

                                MEMENTO_FAQS.forEachIndexed { index, faq ->
                                    val expanded = expandedFaqIndex == index
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (expanded) colors.amberTint else colors.cardSoft,
                                        border = BorderStroke(
                                            1.dp,
                                            if (expanded) colors.amberBorder else colors.cardBorder
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                expandedFaqIndex = if (expanded) -1 else index
                                            }
                                            .testTag("settings_faq_item_$index")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = faq.question,
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontWeight = FontWeight.SemiBold
                                                    ),
                                                    color = colors.inkPrimary,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Icon(
                                                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                                    contentDescription = if (expanded) "Contraer" else "Expandir",
                                                    tint = colors.amberText
                                                )
                                            }
                                            AnimatedVisibility(visible = expanded) {
                                                Text(
                                                    text = faq.answer,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.muted
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onReplayGuide,
                                        border = BorderStroke(1.dp, colors.cardBorder),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_replay_guide_btn")
                                    ) {
                                        Text("Ver tutorial", color = colors.inkPrimary)
                                    }
                                    OutlinedButton(
                                        onClick = onReplaySplash,
                                        border = BorderStroke(1.dp, colors.redBorder),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_replay_splash_btn")
                                    ) {
                                        Text("Ver entrada", color = colors.redBright)
                                    }
                                }
                            }
                        }
                    }

                    // 6. Logout / Close Session
                    item(key = "settings_logout") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.cardGlass,
                            border = BorderStroke(1.dp, colors.redBorder),
                            shadowElevation = if (colors.isDark) 0.dp else 3.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Sesión",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.inkPrimary
                                )
                                Text(
                                    text = "Cierra sesión para ingresar con otro nombre de usuario en este dispositivo.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.muted
                                )
                                OutlinedButton(
                                    onClick = { showLogoutDialog = true },
                                    border = BorderStroke(1.dp, colors.redBorder),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_logout_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Logout,
                                        contentDescription = null,
                                        tint = colors.redBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Cerrar sesión", color = colors.redBright)
                                }
                            }
                        }
                    }
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }
    }

    if (showSoundPicker) {
        AlarmSoundPickerDialog(
            title = "Sonido de tus alarmas",
            subtitle = "Toca cualquier tono para escucharlo antes de guardar.",
            initialSoundUri = uiState.defaultAlarmSoundUri,
            onConfirm = { uri, label ->
                onUpdateDefaultAlarmSound(uri, label)
                showSoundPicker = false
            },
            onDismiss = { showSoundPicker = false }
        )
    }

    if (showAlarmDialogPreview) {
        val sampleAlarm = remember(
            uiState.nowMillis,
            uiState.defaultAlarmSoundUri,
            uiState.defaultAlarmSoundTitle
        ) {
            AgendaItemEntity(
                id = -1L,
                title = "Despertar y repasar",
                notes = "Así se abre tu alarma en Memento (${uiState.defaultAlarmSoundTitle.ifBlank { "Pulso Memento" }}).",
                triggerAtMillis = uiState.nowMillis,
                alertMode = AlertMode.ALARM,
                soundUri = uiState.defaultAlarmSoundUri,
                soundTitle = uiState.defaultAlarmSoundTitle
            )
        }
        FocusedAlarmAlertDialog(
            item = sampleAlarm,
            onSnooze = { showAlarmDialogPreview = false },
            onComplete = { showAlarmDialogPreview = false },
            onDismiss = { showAlarmDialogPreview = false },
            isPreview = true
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = colors.datePickerSurface,
            title = { Text("¿Cerrar sesión?", color = colors.inkPrimary) },
            text = {
                Text(
                    text = "Volverás a la pantalla de bienvenida para ingresar un nuevo nombre. Tus tareas y alarmas permanecerán guardadas.",
                    color = colors.muted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.redPrimary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("settings_logout_confirm_btn")
                ) {
                    Text("Cerrar sesión")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancelar", color = colors.muted)
                }
            }
        )
    }
}
