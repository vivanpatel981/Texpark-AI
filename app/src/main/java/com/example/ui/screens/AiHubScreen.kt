package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.ads.NativeAdCardSlot
import com.example.ads.NativeAdStyle
import com.example.ads.rememberNativeAdSlotStore
import com.example.ai.ToolCostCatalog
import com.example.analytics.StudioAnalytics
import com.example.data.ChatThread
import com.example.data.DailyStreakCatalog
import com.example.data.GenerationHistoryItem
import com.example.firebase.isLikelyAppCheckError
import com.example.media.VoiceDictationController
import com.example.media.createTempCameraImageUri
import com.example.media.loadScaledBitmapFromUri
import com.example.ui.components.AppCheckDiagnosticCard
import com.example.ui.components.DailyStreakPill
import com.example.ui.components.RichAiMarkdownContent
import com.example.ui.components.TexparkLogoMark
import com.example.ui.theme.CyanBright
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.IndigoBright
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.viewmodel.DataUiState
import com.example.viewmodel.StudioViewModel
import kotlinx.coroutines.launch

private val WarmGoldAccent = Color(0xFFD4A754)
private val StarterBlueOutline = Color(0xFF3E68E6)
private val NewChatButtonBlue = Color(0xFF2B6DF5)

@Composable
fun AiHubScreen(
    viewModel: StudioViewModel,
    userDisplayName: String,
    userPhotoUrl: String?,
    onOpenGallery: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenWallet: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileState as? DataUiState.Success)?.data
    val rebelsBalance = profile?.rebelsBalance ?: 100L
    val streakCount = profile?.streakCount ?: 1L
    val claimedToday = profile?.lastStreakRewardDate == DailyStreakCatalog.todayDateString()

    val messages by viewModel.omniMessages.collectAsStateWithLifecycle()
    val streaming by viewModel.omniStreaming.collectAsStateWithLifecycle()
    val chatError by viewModel.omniError.collectAsStateWithLifecycle()
    val historyState by viewModel.historyState.collectAsStateWithLifecycle()
    val chatThreadsState by viewModel.chatThreadsState.collectAsStateWithLifecycle()
    val activeThreadId by viewModel.activeChatThreadId.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val nativeAdStore = rememberNativeAdSlotStore()

    var inputText by rememberSaveable { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var showAttachMenu by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var isListening by remember { mutableStateOf(false) }
    var dictationBaseText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        StudioAnalytics.trackScreenView("texpark_chat", "AiHubScreen")
    }

    val voiceController = remember(context) {
        VoiceDictationController(
            context = context,
            onPartialText = { partial ->
                inputText = VoiceDictationController.mergeDictatedText(dictationBaseText, partial)
            },
            onFinalText = { finalText ->
                inputText = VoiceDictationController.mergeDictatedText(dictationBaseText, finalText)
                StudioAnalytics.trackChatVoiceInput("completed")
            },
            onListeningChanged = { active ->
                isListening = active
            },
            onError = { err ->
                StudioAnalytics.trackChatVoiceInput("error")
                onShowToast(err)
            }
        )
    }

    DisposableEffect(voiceController) {
        onDispose {
            voiceController.release()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            dictationBaseText = inputText
            StudioAnalytics.trackChatVoiceInput("started")
            voiceController.startListening()
        } else {
            StudioAnalytics.trackChatVoiceInput("permission_denied")
            onShowToast("Microphone permission is required for voice input")
        }
    }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = loadScaledBitmapFromUri(context, uri)
                if (bmp != null) {
                    attachedBitmap = bmp
                    StudioAnalytics.trackChatImageAttached("gallery")
                } else {
                    onShowToast("Could not load selected image")
                }
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { captured ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (captured && uri != null) {
            scope.launch {
                val bmp = loadScaledBitmapFromUri(context, uri)
                if (bmp != null) {
                    attachedBitmap = bmp
                    StudioAnalytics.trackChatImageAttached("camera")
                } else {
                    onShowToast("Could not load captured photo")
                }
            }
        }
    }

    val chatHistory = remember(historyState) {
        (historyState as? DataUiState.Success)?.data
            ?.filter { it.toolType == "TEXPARK_CHAT" || it.toolType == "GEMINI_CHAT" }
            .orEmpty()
    }
    val chatThreads = remember(chatThreadsState) {
        (chatThreadsState as? DataUiState.Success)?.data.orEmpty()
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        } else {
            nativeAdStore.clear()
        }
    }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val sidebarBg = if (isDark) Color(0xFF0C1021) else MaterialTheme.colorScheme.surface
    val mainBg = if (isDark) Color(0xFF0A0D1C) else MaterialTheme.colorScheme.background
    val composerBg = if (isDark) Color(0xFF0B0F1E) else MaterialTheme.colorScheme.surface
    val dividerColor = if (isDark) Color(0xFF1F2744) else MaterialTheme.colorScheme.outlineVariant
    val chipGold = if (isDark) WarmGoldAccent else MaterialTheme.colorScheme.primary

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = true,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = sidebarBg,
                modifier = Modifier.width(280.dp)
            ) {
                TexparkHistorySidebar(
                    dividerColor = dividerColor,
                    userDisplayName = userDisplayName,
                    userPhotoUrl = userPhotoUrl,
                    streakCount = streakCount,
                    claimedToday = claimedToday,
                    chatThreads = chatThreads,
                    activeThreadId = activeThreadId,
                    chatHistory = chatHistory,
                    onNewChat = {
                        viewModel.clearOmniChat()
                        scope.launch { drawerState.close() }
                    },
                    onSelectThread = { thread ->
                        viewModel.selectChatThread(thread.id)
                        scope.launch { drawerState.close() }
                    },
                    onDeleteThread = { thread ->
                        viewModel.deleteChatThread(thread.id)
                    },
                    onSelectHistory = { item ->
                        viewModel.loadChatFromHistory(item.prompt, item.summary)
                        scope.launch { drawerState.close() }
                    },
                    onOpenGallery = {
                        scope.launch { drawerState.close() }
                        onOpenGallery()
                    },
                    onOpenProfile = {
                        scope.launch { drawerState.close() }
                        onOpenProfile()
                    },
                    onOpenWallet = {
                        scope.launch { drawerState.close() }
                        onOpenWallet()
                    }
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(mainBg)
        ) {
            // Main Full-Width Chat Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(
                        if (isDark) {
                            Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF1F2A56).copy(alpha = 0.42f),
                                    Color(0xFF2F281C).copy(alpha = 0.22f),
                                    mainBg
                                ),
                                center = Offset(480f, 360f),
                                radius = 780f
                            )
                        } else {
                            Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
                                    mainBg
                                )
                            )
                        }
                    )
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Top Bar with Hamburger Drawer Trigger
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = {
                                    StudioAnalytics.trackChatAction("history_opened")
                                    scope.launch { drawerState.open() }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("texpark_sidebar_toggle")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Menu,
                                    contentDescription = "Open History Drawer",
                                    tint = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Texpark AI",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Texpark-7 Model",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RebelsWalletPill(
                                balance = rebelsBalance,
                                onClick = onOpenWallet
                            )
                            UserAvatarButton(
                                displayName = userDisplayName,
                                photoUrl = userPhotoUrl,
                                ringColor = if (isDark) WarmGoldAccent else MaterialTheme.colorScheme.secondary,
                                size = 36.dp,
                                onClick = onOpenProfile,
                                modifier = Modifier.testTag("header_avatar_profile_button")
                            )
                        }
                    }

                    if (messages.isEmpty()) {
                        TexparkHeroEmptyState(
                            isDark = isDark,
                            chipGold = chipGold,
                            onSelectStarter = { prompt ->
                                StudioAnalytics.trackChatAction("starter_selected")
                                viewModel.sendOmniMessage(prompt, isStarterPrompt = true)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (activeThreadId != null) {
                                        Icon(
                                            imageVector = Icons.Rounded.CloudDone,
                                            contentDescription = "Realtime cloud sync active",
                                            tint = CyanBright,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = if (activeThreadId != null) {
                                            "${messages.size} messages • Live sync"
                                        } else {
                                            "${messages.size} messages"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = onOpenGallery,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("texpark_chat_gallery_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Collections,
                                            contentDescription = "Open Gallery",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.clearOmniChat() },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("texpark_chat_clear_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteSweep,
                                            contentDescription = "New Chat",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(messages, key = { it.id }) { msg ->
                                    val isUser = msg.isUser
                                    val bubbleShape = if (isUser) {
                                        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp)
                                    } else {
                                        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)
                                    }
                                    val bg = if (isUser) NewChatButtonBlue else MaterialTheme.colorScheme.surface
                                    val fg = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface
                                    val codeBg = if (isUser) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant

                                    val isLastMessage = msg.id == messages.lastOrNull()?.id
                                    val showInlineAd = !isUser && msg.text.isNotBlank() && (!streaming || !isLastMessage)

                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                                        ) {
                                            Card(
                                                shape = bubbleShape,
                                                colors = CardDefaults.cardColors(containerColor = bg),
                                                modifier = Modifier
                                                    .widthIn(max = 350.dp)
                                                    .then(
                                                        if (!isUser) Modifier.border(0.8.dp, dividerColor, bubbleShape)
                                                        else Modifier
                                                    )
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(14.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = if (isUser) "You" else "Texpark AI",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isUser) Color.White.copy(alpha = 0.85f) else chipGold
                                                        )
                                                        if (!isUser && msg.text.isNotBlank()) {
                                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                                IconButton(
                                                                    onClick = {
                                                                        clipboard.setText(AnnotatedString(msg.text))
                                                                        StudioAnalytics.trackChatAction("copy_reply")
                                                                        onShowToast("Copied reply")
                                                                    },
                                                                    modifier = Modifier.size(48.dp)
                                                                ) {
                                                                    Icon(
                                                                        Icons.Rounded.ContentCopy,
                                                                        contentDescription = "Copy",
                                                                        modifier = Modifier.size(16.dp),
                                                                        tint = fg.copy(alpha = 0.8f)
                                                                    )
                                                                }
                                                                IconButton(
                                                                    onClick = {
                                                                        viewModel.trySpendToolRebels(
                                                                            cost = ToolCostCatalog.NOTES_SAVE_COST,
                                                                            actionLabel = "Texpark AI: Save Reply to Notes",
                                                                            toolType = "NOTES_SAVE"
                                                                        ) {
                                                                            viewModel.saveNote("Texpark AI Reply", msg.text, "texpark_chat")
                                                                            StudioAnalytics.trackChatAction("save_note")
                                                                            onShowToast("Saved to Notes Vault (${ToolCostCatalog.NOTES_SAVE_COST} R)")
                                                                        }
                                                                    },
                                                                    modifier = Modifier.size(48.dp)
                                                                ) {
                                                                    Icon(
                                                                        Icons.Rounded.BookmarkAdd,
                                                                        contentDescription = "Save Note",
                                                                        modifier = Modifier.size(16.dp),
                                                                        tint = fg.copy(alpha = 0.8f)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }

                                                    if (msg.imageBitmap != null) {
                                                        Image(
                                                            bitmap = msg.imageBitmap.asImageBitmap(),
                                                            contentDescription = "Attached image",
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .heightIn(min = 120.dp, max = 220.dp)
                                                                .clip(RoundedCornerShape(12.dp))
                                                                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                                        )
                                                    } else if (msg.hasImageAttachment) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(8.dp))
                                                                .background(Color.White.copy(alpha = 0.14f))
                                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.PhotoLibrary,
                                                                contentDescription = null,
                                                                tint = fg.copy(alpha = 0.85f),
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                            Text(
                                                                text = "Image attachment",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = fg.copy(alpha = 0.85f)
                                                            )
                                                        }
                                                    }

                                                    if (isUser) {
                                                        Text(
                                                            text = msg.text,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = fg
                                                        )
                                                    } else {
                                                        RichAiMarkdownContent(
                                                            markdown = msg.text.ifBlank { "Thinking..." },
                                                            textColor = fg,
                                                            inlineCodeBg = codeBg,
                                                            onCopyCode = onShowToast
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        if (showInlineAd) {
                                            NativeAdCardSlot(
                                                style = NativeAdStyle.CHAT_RESPONSE,
                                                slotKey = "chat_${msg.id}",
                                                store = nativeAdStore
                                            )
                                        }
                                    }
                                }

                                if (chatError != null) {
                                    item {
                                        val errText = chatError.orEmpty()
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = errText,
                                                    color = MaterialTheme.colorScheme.error,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    modifier = Modifier.padding(12.dp)
                                                )
                                            }
                                            if (isLikelyAppCheckError(errText)) {
                                                AppCheckDiagnosticCard(
                                                    highlightedAsError = true,
                                                    onShowToast = onShowToast
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Clean Gemini/ChatGPT-style Bottom Composer with Image Attachment
            HorizontalDivider(thickness = 1.dp, color = dividerColor)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(composerBg)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedVisibility(visible = attachedBitmap != null) {
                    val previewBmp = attachedBitmap
                    if (previewBmp != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.padding(top = 4.dp, end = 6.dp)) {
                                Image(
                                    bitmap = previewBmp.asImageBitmap(),
                                    contentDescription = "Selected image preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.2.dp, chipGold, RoundedCornerShape(12.dp))
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF101629),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(24.dp)
                                        .border(1.dp, chipGold, CircleShape)
                                        .clip(CircleShape)
                                        .clickable { attachedBitmap = null }
                                        .testTag("texpark_remove_attachment_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove attached image",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = isListening) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ErrorCoral.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ErrorCoral.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .testTag("texpark_listening_indicator")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = null,
                                    tint = ErrorCoral,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Listening... Speak clearly",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ErrorCoral
                                )
                            }
                            Text(
                                text = "Stop",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = ErrorCoral,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { voiceController.stopListening() }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val inputContainer = if (isDark) Color(0xFF101629) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    val inputBorder = if (isDark) Color(0xFF283252) else MaterialTheme.colorScheme.outline

                    Box {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(inputContainer)
                                .border(1.dp, inputBorder, CircleShape)
                                .clickable(enabled = !streaming) { showAttachMenu = true }
                                .testTag("texpark_attach_image_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Attach image",
                                tint = chipGold,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showAttachMenu,
                            onDismissRequest = { showAttachMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Photo Gallery") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                                },
                                onClick = {
                                    showAttachMenu = false
                                    galleryPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.testTag("texpark_attach_gallery_option")
                            )
                            DropdownMenuItem(
                                text = { Text("Take Photo") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null)
                                },
                                onClick = {
                                    showAttachMenu = false
                                    try {
                                        val captureUri = createTempCameraImageUri(context)
                                        pendingCameraUri = captureUri
                                        cameraLauncher.launch(captureUri)
                                    } catch (_: Exception) {
                                        pendingCameraUri = null
                                        onShowToast("No camera app available on this device.")
                                    }
                                },
                                modifier = Modifier.testTag("texpark_attach_camera_option")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = {
                            Text(
                                text = buildAnnotatedString {
                                    append("Message Texpark AI ")
                                    withStyle(SpanStyle(color = chipGold, fontWeight = FontWeight.SemiBold)) {
                                        append("(${ToolCostCatalog.TEXPARK_CHAT_COST} R)")
                                    }
                                    append("...")
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        maxLines = 4,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = inputContainer,
                            unfocusedContainerColor = inputContainer,
                            focusedBorderColor = StarterBlueOutline,
                            unfocusedBorderColor = inputBorder
                        ),
                        textStyle = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("texpark_chat_input")
                    )

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (isListening) ErrorCoral.copy(alpha = 0.22f) else inputContainer)
                            .border(
                                width = if (isListening) 1.5.dp else 1.dp,
                                color = if (isListening) ErrorCoral else inputBorder,
                                shape = CircleShape
                            )
                            .clickable(enabled = !streaming) {
                                if (isListening) {
                                    voiceController.stopListening()
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        dictationBaseText = inputText
                                        StudioAnalytics.trackChatVoiceInput("started")
                                        voiceController.startListening()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            }
                            .testTag("texpark_mic_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = if (isListening) "Stop voice input" else "Voice input",
                            tint = if (isListening) ErrorCoral else chipGold,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    val canSend = !streaming && (inputText.isNotBlank() || attachedBitmap != null)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = if (canSend || streaming) {
                                        listOf(chipGold.copy(alpha = 0.42f), Color(0xFF1B2446))
                                    } else {
                                        listOf(Color(0xFF2A2622), Color(0xFF141A33))
                                    }
                                )
                            )
                            .border(
                                width = 1.5.dp,
                                color = if (canSend) chipGold else chipGold.copy(alpha = 0.45f),
                                shape = CircleShape
                            )
                            .clickable(enabled = canSend) {
                                val textToSend = inputText.trim()
                                val imageToSend = attachedBitmap
                                inputText = ""
                                attachedBitmap = null
                                viewModel.sendOmniMessage(textToSend, imageToSend)
                            }
                            .testTag("texpark_chat_send_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (streaming) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = chipGold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = "Send Message",
                                tint = if (canSend) chipGold else chipGold.copy(alpha = 0.7f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TexparkHistorySidebar(
    dividerColor: Color,
    userDisplayName: String,
    userPhotoUrl: String?,
    streakCount: Long,
    claimedToday: Boolean,
    chatThreads: List<ChatThread>,
    activeThreadId: String?,
    chatHistory: List<GenerationHistoryItem>,
    onNewChat: () -> Unit,
    onSelectThread: (ChatThread) -> Unit,
    onDeleteThread: (ChatThread) -> Unit,
    onSelectHistory: (GenerationHistoryItem) -> Unit,
    onOpenGallery: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenWallet: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            TexparkLogoMark(size = 38.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Texpark AI",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Texpark-7 • Realtime",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Button(
            onClick = onNewChat,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = NewChatButtonBlue,
                contentColor = Color.White
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("texpark_new_chat_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.ChatBubbleOutline,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "New Chat",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Chats",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
            DailyStreakPill(
                streakCount = streakCount,
                claimedToday = claimedToday,
                onClick = onOpenWallet
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (chatThreads.isEmpty() && chatHistory.isEmpty()) {
                item {
                    Text(
                        text = "Your realtime Texpark chats will appear here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            } else {
                if (chatThreads.isNotEmpty()) {
                    items(chatThreads.take(30), key = { "thread_${it.id}" }) { thread ->
                        val isSelected = thread.id == activeThreadId
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) {
                                NewChatButtonBlue.copy(alpha = 0.16f)
                            } else {
                                Color.Transparent
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .then(
                                    if (isSelected) {
                                        Modifier.border(
                                            1.dp,
                                            NewChatButtonBlue.copy(alpha = 0.45f),
                                            RoundedCornerShape(10.dp)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectThread(thread) }
                                .testTag("texpark_thread_item_${thread.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 6.dp, bottom = 6.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = thread.title.ifBlank { "Texpark Chat" },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = thread.preview.ifBlank { "${thread.messageCount} messages" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteThread(thread) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("texpark_delete_thread_${thread.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete chat thread",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(chatHistory.take(20), key = { it.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectHistory(item) }
                        ) {
                            Box(
                                contentAlignment = Alignment.CenterStart,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = item.prompt.ifBlank { "Texpark Chat" },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.9f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenGallery)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Collections,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Open Gallery (${maxOf(chatThreads.size, chatHistory.size)})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        HorizontalDivider(thickness = 1.dp, color = dividerColor)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onOpenProfile)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            UserAvatarButton(
                displayName = userDisplayName,
                photoUrl = userPhotoUrl,
                ringColor = IndigoBright,
                size = 32.dp,
                onClick = onOpenProfile
            )
            Text(
                text = userDisplayName,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun TexparkHeroEmptyState(
    isDark: Boolean,
    chipGold: Color,
    onSelectStarter: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val starters = remember {
        listOf(
            "Explain quantum entanglement simply using Texpark AI.",
            "Draft a python script for data scraping using Texpark AI.",
            "Brainstorm 10 product launch tagline ideas with Texpark AI."
        )
    }
    val frameBg = if (isDark) Color(0xFF0C1226).copy(alpha = 0.86f) else MaterialTheme.colorScheme.surface
    val cardBg = if (isDark) Color(0xFF101933).copy(alpha = 0.92f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = CyanBright,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = Color(0xFF6BA5FF), fontWeight = FontWeight.Bold)) {
                        append("Texpark ")
                    }
                    withStyle(SpanStyle(color = chipGold, fontWeight = FontWeight.Bold)) {
                        append("AI")
                    }
                },
                style = MaterialTheme.typography.headlineSmall
            )
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = chipGold.copy(alpha = 0.22f)
            ) {
                Text(
                    text = "${ToolCostCatalog.TEXPARK_CHAT_COST} R",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    color = chipGold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text = "Ask anything or attach a photo. Your conversations are synced securely with Texpark AI.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 420.dp)
        )

        Spacer(Modifier.height(20.dp))

        Box(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(frameBg)
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            StarterBlueOutline,
                            CyanBright.copy(alpha = 0.55f),
                            StarterBlueOutline
                        )
                    ),
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                starters.forEachIndexed { index, starter ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = cardBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .border(
                                width = 1.dp,
                                color = StarterBlueOutline.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectStarter(starter) }
                            .testTag("texpark_starter_prompt_$index")
                    ) {
                        Text(
                            text = starter,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UserAvatarButton(
    displayName: String,
    photoUrl: String?,
    ringColor: Color,
    size: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(maxOf(size, 48.dp))
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (!photoUrl.isNullOrBlank()) {
            AsyncImage(
                model = photoUrl,
                contentDescription = "Open User Profile",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .border(1.5.dp, ringColor, CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(IndigoPrimary, CyanBright))
                    )
                    .border(1.5.dp, ringColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = displayName.trim().take(1).uppercase().ifEmpty { "C" },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}
