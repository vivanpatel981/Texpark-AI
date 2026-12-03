package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ads.AdMobController
import com.example.ads.TopAdBannerSlot
import com.example.analytics.StudioAnalytics
import com.example.auth.attemptAutoSignIn
import com.example.crash.StudioCrashlytics
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.i18n.LocalStudioStrings
import com.example.i18n.StudioStrings
import com.example.i18n.stringsFor
import com.example.notifications.NotificationHelper
import com.example.ui.components.DailyStreakCelebrationDialog
import com.example.ui.components.TexparkLogoMark
import com.example.ui.screens.AiHubScreen
import com.example.ui.screens.AllToolsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.RebelsWalletModal
import com.example.ui.screens.UserProfileScreen
import com.example.ui.theme.TexparkStudioTheme
import com.example.viewmodel.DataUiState
import com.example.viewmodel.StudioViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class StudioNavTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TEXPARK_AI(Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    GALLERY(Icons.Rounded.Collections, Icons.Outlined.Collections),
    ALL_TOOLS(Icons.Rounded.GridView, Icons.Outlined.GridView)
}

private fun StudioNavTab.label(strings: StudioStrings): String = when (this) {
    StudioNavTab.TEXPARK_AI -> strings.navAiHub
    StudioNavTab.GALLERY -> strings.navGallery
    StudioNavTab.ALL_TOOLS -> strings.navAllTools
}

@Composable
fun TexparkRootApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    LaunchedEffect(Unit) {
        withFrameNanos { }
        withContext(Dispatchers.IO) {
            StudioCrashlytics.init(context)
            StudioAnalytics.init(context)
            NotificationHelper.syncFcmSubscriptions(context)
        }
        AdMobController.initializeIfEnabled(context, initialDelayMs = 800L)
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {},
            onUnauthenticated = {},
            scope = scope
        )
    }

    val user = currentUser
    if (user == null) {
        LaunchedEffect(Unit) {
            StudioCrashlytics.setSessionState(signedIn = false)
            StudioCrashlytics.setActiveScreen("auth")
        }
        TexparkStudioTheme(darkTheme = true) {
            AuthScreen(onAuthSuccess = {})
        }
    } else {
        key(user.uid) {
            val viewModel: StudioViewModel = viewModel(
                key = user.uid,
                factory = StudioViewModel.provideFactory(context.applicationContext, user.uid)
            )

            LaunchedEffect(user.uid) {
                viewModel.syncUserProfile(
                    displayName = user.displayName ?: user.email?.substringBefore("@") ?: "Creator",
                    photoUrl = user.photoUrl?.toString()
                )
            }

            val profileState by viewModel.profileState.collectAsStateWithLifecycle()
            val profile = (profileState as? DataUiState.Success)?.data
            val darkTheme = profile?.darkTheme ?: true
            val themeAccent = profile?.themeAccent ?: "indigo_cyan"
            val appLanguage = profile?.appLanguage ?: "en"
            val rebelsBalance = profile?.rebelsBalance ?: 100L
            val activeDisplayName = profile?.displayName?.ifBlank { user.displayName } ?: user.displayName ?: "Creator"
            val studioStrings = remember(appLanguage) { stringsFor(appLanguage) }

            LaunchedEffect(user.uid, appLanguage) {
                StudioCrashlytics.setSessionState(signedIn = true, appLanguage = appLanguage)
            }

            CompositionLocalProvider(LocalStudioStrings provides studioStrings) {
                TexparkStudioTheme(darkTheme = darkTheme, accentKey = themeAccent) {
                    UnifiedStudioShell(
                        viewModel = viewModel,
                        userDisplayName = activeDisplayName,
                        userEmail = user.email,
                        userPhotoUrl = user.photoUrl?.toString(),
                        darkTheme = darkTheme,
                        themeAccent = themeAccent,
                        appLanguage = appLanguage,
                        rebelsBalance = rebelsBalance,
                        onSignOut = {
                            signOutUser(credentialManager, scope)
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnifiedStudioShell(
    viewModel: StudioViewModel,
    userDisplayName: String,
    userEmail: String?,
    userPhotoUrl: String?,
    darkTheme: Boolean,
    themeAccent: String,
    appLanguage: String,
    rebelsBalance: Long,
    onSignOut: () -> Unit
) {
    val strings = LocalStudioStrings.current
    var activeTab by rememberSaveable { mutableStateOf(StudioNavTab.TEXPARK_AI) }
    var fontsSubTab by rememberSaveable { mutableIntStateOf(0) }
    var activeToolId by rememberSaveable { mutableStateOf<String?>(null) }
    var showWalletModal by rememberSaveable { mutableStateOf(false) }
    var showProfileScreen by rememberSaveable { mutableStateOf(false) }

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val actionError by viewModel.actionError.collectAsStateWithLifecycle()
    val insufficientNeeded by viewModel.insufficientRebelsNeeded.collectAsStateWithLifecycle()
    val dailyStreakReward by viewModel.dailyStreakReward.collectAsStateWithLifecycle()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            NotificationHelper.syncFcmSubscriptions(context)
        }
    }

    LaunchedEffect(activeTab, activeToolId, showProfileScreen, showWalletModal) {
        val screenName = when {
            showWalletModal -> "rebels_wallet"
            showProfileScreen -> "user_profile"
            else -> activeTab.name.lowercase()
        }
        StudioCrashlytics.setActiveScreen(screenName, activeTool = activeToolId)
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            withFrameNanos { }
            delay(1500L)
            val shouldPrompt = withContext(Dispatchers.IO) {
                NotificationHelper.shouldPromptRuntimePermission(context)
            }
            if (shouldPrompt) {
                withContext(Dispatchers.IO) {
                    NotificationHelper.markRuntimePermissionPrompted(context)
                }
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(actionError) {
        val err = actionError
        if (err != null) {
            snackbarHostState.showSnackbar(err)
            viewModel.clearActionError()
        }
    }

    val showToast: (String) -> Unit = { message ->
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        StudioNavTab.entries.forEach { tab ->
                            val selected = !showProfileScreen && activeTab == tab
                            val label = tab.label(strings)
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    showProfileScreen = false
                                    activeTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                TopAdBannerSlot(modifier = Modifier.fillMaxWidth())

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            header = {
                                Box(modifier = Modifier.padding(vertical = 12.dp)) {
                                    TexparkLogoMark(size = 38.dp)
                                }
                            }
                        ) {
                            StudioNavTab.entries.forEach { tab ->
                                val selected = !showProfileScreen && activeTab == tab
                                val label = tab.label(strings)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        showProfileScreen = false
                                        activeTab = tab
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        if (showProfileScreen) {
                            UserProfileScreen(
                                viewModel = viewModel,
                                fallbackDisplayName = userDisplayName,
                                userEmail = userEmail,
                                userPhotoUrl = userPhotoUrl,
                                onBack = { showProfileScreen = false },
                                onOpenSettings = {
                                    showProfileScreen = false
                                    activeToolId = "settings"
                                    activeTab = StudioNavTab.ALL_TOOLS
                                },
                                onOpenWallet = { showWalletModal = true },
                                onOpenGallery = {
                                    showProfileScreen = false
                                    activeTab = StudioNavTab.GALLERY
                                },
                                onSignOut = onSignOut,
                                onShowToast = showToast
                            )
                        } else {
                            when (activeTab) {
                                StudioNavTab.TEXPARK_AI -> AiHubScreen(
                                    viewModel = viewModel,
                                    userDisplayName = userDisplayName,
                                    userPhotoUrl = userPhotoUrl,
                                    onOpenGallery = { activeTab = StudioNavTab.GALLERY },
                                    onOpenProfile = { showProfileScreen = true },
                                    onOpenWallet = { showWalletModal = true },
                                    onShowToast = showToast
                                )

                                StudioNavTab.GALLERY -> GalleryScreen(
                                    viewModel = viewModel,
                                    onOpenAiHub = {
                                        activeTab = StudioNavTab.TEXPARK_AI
                                    },
                                    onOpenWallet = { showWalletModal = true },
                                    onShowToast = showToast
                                )

                                StudioNavTab.ALL_TOOLS -> AllToolsScreen(
                                    viewModel = viewModel,
                                    activeToolId = activeToolId,
                                    fontsInitialSubTab = fontsSubTab,
                                    userDisplayName = userDisplayName,
                                    userEmail = userEmail,
                                    darkTheme = darkTheme,
                                    themeAccent = themeAccent,
                                    appLanguage = appLanguage,
                                    rebelsBalance = rebelsBalance,
                                    onSelectTool = { activeToolId = it },
                                    onOpenTexparkAi = {
                                        activeToolId = null
                                        activeTab = StudioNavTab.TEXPARK_AI
                                    },
                                    onOpenGallery = {
                                        activeToolId = null
                                        activeTab = StudioNavTab.GALLERY
                                    },
                                    onOpenProfile = { showProfileScreen = true },
                                    onOpenWallet = { showWalletModal = true },
                                    onSignOut = onSignOut,
                                    onShowToast = showToast
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWalletModal || insufficientNeeded != null) {
        RebelsWalletModal(
            viewModel = viewModel,
            neededRebels = insufficientNeeded,
            onDismiss = {
                showWalletModal = false
                viewModel.clearInsufficientRebels()
            },
            onShowToast = showToast
        )
    }

    dailyStreakReward?.let { reward ->
        LaunchedEffect(reward.streakDay, reward.bonusRebels) {
            NotificationHelper.showNotification(
                context = context,
                channelId = NotificationHelper.CHANNEL_DAILY_STREAK,
                title = "Day ${reward.streakDay} Streak Bonus Unlocked",
                body = "+${reward.bonusRebels} Rebels credited to your wallet. Balance: ${reward.newBalance} R."
            )
        }
        DailyStreakCelebrationDialog(
            reward = reward,
            onDismiss = { viewModel.dismissDailyStreakReward() },
            onOpenWallet = {
                viewModel.dismissDailyStreakReward()
                showWalletModal = true
            }
        )
    }
}
