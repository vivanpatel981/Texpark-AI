package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.ToolCostCatalog
import com.example.i18n.LocalStudioStrings
import com.example.i18n.SupportedAppLanguages
import com.example.notifications.NotificationHelper
import com.example.ui.components.RebelsCoinVector
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.StudioThemeAccents
import com.example.viewmodel.DataUiState
import com.example.viewmodel.StudioViewModel

@Composable
fun NotesVaultView(viewModel: StudioViewModel, onShowToast: (String) -> Unit) {
    val state by viewModel.notesState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    var search by rememberSaveable { mutableStateOf("") }
    var showEditor by remember { mutableStateOf(false) }
    var editTitle by remember { mutableStateOf("") }
    var editBody by remember { mutableStateOf("") }
    var editId by remember { mutableStateOf<String?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editId = null
                    editTitle = ""
                    editBody = ""
                    showEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_note_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "New Note")
            }
        }
    ) { pad ->
        Column(modifier = Modifier.fillMaxSize().padding(pad).padding(horizontal = 16.dp)) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Search Notes Vault") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))

            when (val s = state) {
                is DataUiState.Loading -> Text("Syncing notes...", style = MaterialTheme.typography.bodyMedium)
                is DataUiState.Error -> Text(s.message, color = MaterialTheme.colorScheme.error)
                is DataUiState.Success -> {
                    val notes = s.data
                        .filter { search.isBlank() || it.title.contains(search, true) || it.content.contains(search, true) }
                        .sortedByDescending { it.pinned }
                    if (notes.isEmpty()) {
                        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                            Text("No notes yet. Tap + to create your first cloud-synced note.", modifier = Modifier.padding(18.dp))
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 84.dp)) {
                            items(notes, key = { it.id }) { note ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        editId = note.id
                                        editTitle = note.title
                                        editBody = note.content
                                        showEditor = true
                                    }
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            Text(note.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                            IconButton(onClick = { viewModel.toggleNotePin(note.id, !note.pinned) }) {
                                                Icon(Icons.Rounded.PushPin, contentDescription = "Pin", tint = if (note.pinned) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            IconButton(onClick = {
                                                clipboard.setText(AnnotatedString(note.content))
                                                onShowToast("Copied note")
                                            }) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Note")
                                            }
                                            IconButton(onClick = { viewModel.deleteNote(note.id) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Note")
                                            }
                                        }
                                        Text(note.content, style = MaterialTheme.typography.bodyMedium, maxLines = 4)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        AlertDialog(
            onDismissRequest = { showEditor = false },
            title = { Text(if (editId == null) "New Note" else "Edit Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = editTitle, onValueChange = { editTitle = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = editBody, onValueChange = { editBody = it }, label = { Text("Content") }, minLines = 4, maxLines = 8)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.trySpendToolRebels(
                        cost = ToolCostCatalog.NOTES_SAVE_COST,
                        actionLabel = "Notes Vault: Save \"${editTitle.ifBlank { "Untitled" }.take(32)}\"",
                        toolType = "NOTES_SAVE"
                    ) {
                        viewModel.saveNote(editTitle, editBody, "notes", editId)
                        showEditor = false
                        onShowToast("Saved to Notes Vault (${ToolCostCatalog.NOTES_SAVE_COST} R)")
                    }
                }) { Text("Save (${ToolCostCatalog.NOTES_SAVE_COST} R)") }
            },
            dismissButton = { TextButton(onClick = { showEditor = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioSettingsView(
    viewModel: StudioViewModel,
    userDisplayName: String,
    userEmail: String?,
    darkTheme: Boolean,
    themeAccent: String,
    appLanguage: String,
    rebelsBalance: Long,
    onOpenWallet: () -> Unit,
    onShowToast: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalStudioStrings.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var notifSnapshot by remember { mutableStateOf(NotificationHelper.readSnapshot(context)) }
    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            NotificationHelper.setPushEnabled(context, true)
            NotificationHelper.syncFcmSubscriptions(context)
            onShowToast("Push notifications enabled")
        } else {
            onShowToast("Enable notifications in Android settings to receive alerts")
        }
        notifSnapshot = NotificationHelper.readSnapshot(context)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Signed in with Google", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                Text(userDisplayName, style = MaterialTheme.typography.titleLarge)
                if (!userEmail.isNullOrBlank()) {
                    Text(userEmail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Card(
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.clickable(onClick = onOpenWallet)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    RebelsCoinVector(size = 32.dp)
                    Column {
                        Text("$rebelsBalance ${strings.rebelsLabel}", style = MaterialTheme.typography.titleMedium)
                        Text("Tap to earn +250 video ad or +500 referral", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text("Wallet", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
            }
        }

        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(strings.darkModeLabel, style = MaterialTheme.typography.titleMedium)
                        Text("Synced across your devices", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = darkTheme,
                        onCheckedChange = { viewModel.toggleDarkTheme(it) },
                        modifier = Modifier.testTag("dark_theme_switch")
                    )
                }

                Text(strings.themeColorLabel, style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StudioThemeAccents.forEach { preset ->
                        val selected = preset.key == themeAccent
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .border(
                                    width = if (selected) 1.5.dp else 0.dp,
                                    color = if (selected) MaterialTheme.colorScheme.secondary else Color.Transparent,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .testTag("theme_accent_${preset.key}")
                                .clickable {
                                    viewModel.setThemeAccent(preset.key)
                                    onShowToast("Theme set to ${preset.label}")
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(preset.primaryDark, preset.secondaryDark))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                    }
                                }
                                Text(preset.label, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.appLanguageLabel, style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SupportedAppLanguages.forEach { lang ->
                        FilterChip(
                            selected = lang.code == appLanguage,
                            onClick = {
                                viewModel.setAppLanguage(lang.code)
                                onShowToast("Language: ${lang.nativeName}")
                            },
                            label = { Text("${lang.nativeName} (${lang.code.uppercase()})") },
                            modifier = Modifier.testTag("lang_chip_${lang.code}")
                        )
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.testTag("push_notifications_card")
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Column {
                            Text("Push Notifications", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (notifSnapshot.hasSystemPermission) "FCM push channel active" else "Tap switch to allow alerts",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = notifSnapshot.pushEnabled && notifSnapshot.hasSystemPermission,
                        onCheckedChange = { wantOn ->
                            if (wantOn && !NotificationHelper.hasNotificationPermission(context) &&
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                            ) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                NotificationHelper.setPushEnabled(context, wantOn)
                                notifSnapshot = NotificationHelper.readSnapshot(context)
                            }
                        },
                        modifier = Modifier.testTag("push_notifications_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Daily Streak & Rebels Alerts", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = notifSnapshot.streakAlertsEnabled,
                        enabled = notifSnapshot.pushEnabled,
                        onCheckedChange = { enabled ->
                            NotificationHelper.setStreakAlertsEnabled(context, enabled)
                            notifSnapshot = NotificationHelper.readSnapshot(context)
                        },
                        modifier = Modifier.testTag("streak_notifications_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Texpark AI Updates", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = notifSnapshot.aiAlertsEnabled,
                        enabled = notifSnapshot.pushEnabled,
                        onCheckedChange = { enabled ->
                            NotificationHelper.setAiAlertsEnabled(context, enabled)
                            notifSnapshot = NotificationHelper.readSnapshot(context)
                        },
                        modifier = Modifier.testTag("ai_notifications_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (!NotificationHelper.hasNotificationPermission(context) &&
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                            ) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                NotificationHelper.setPushEnabled(context, true)
                                val posted = NotificationHelper.showNotification(
                                    context = context,
                                    channelId = NotificationHelper.CHANNEL_AI_UPDATES,
                                    title = "Texpark AI Push Ready",
                                    body = "Notifications are active for Texpark AI replies and daily streak bonuses."
                                )
                                notifSnapshot = NotificationHelper.readSnapshot(context)
                                onShowToast(if (posted) "Test notification sent" else "Turn on notifications to preview")
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("send_test_notification_button")
                    ) {
                        Text("Send Test Notification")
                    }
                    if (!notifSnapshot.fcmToken.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(notifSnapshot.fcmToken.orEmpty()))
                                onShowToast("FCM token copied")
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("copy_fcm_token_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy FCM token", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        Button(
            onClick = onSignOut,
            colors = ButtonDefaults.buttonColors(containerColor = ErrorCoral, contentColor = Color.White),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button")
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
            Spacer(Modifier.size(8.dp))
            Text(strings.signOutLabel)
        }
    }
}
