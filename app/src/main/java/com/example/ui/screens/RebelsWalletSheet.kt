package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ads.AdConfig
import com.example.ads.AdMobController
import com.example.ads.RewardedAdStatus
import com.example.ai.ToolCostCatalog
import com.example.data.RebelsLedgerEntry
import com.example.i18n.LocalStudioStrings
import com.example.ui.components.DailyStreakBonusCard
import com.example.ui.components.RebelsCoinVector
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SuccessMint
import com.example.viewmodel.DataUiState
import com.example.viewmodel.StudioViewModel
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun RebelsWalletPill(
    balance: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f),
        modifier = modifier
            .testTag("rebels_wallet_pill")
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RebelsCoinVector(size = 16.dp)
            Text(
                text = "$balance",
                style = MaterialTheme.typography.labelLarge,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@androidx.compose.material3.ExperimentalMaterial3Api
@Composable
fun RebelsWalletModal(
    viewModel: StudioViewModel,
    neededRebels: Long?,
    onDismiss: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(LocalStudioStrings.current.rebelsWalletTitle, style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Wallet")
                }
            }
            if (neededRebels != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "This action requires $neededRebels Rebels. Watch a video ad (+250) or redeem a referral (+500) to continue.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            Box(modifier = Modifier.fillMaxWidth().heightIn(min = 320.dp, max = 560.dp)) {
                RebelsWalletView(viewModel = viewModel, onShowToast = onShowToast)
            }
        }
    }
}

@Composable
fun RebelsWalletView(
    viewModel: StudioViewModel,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val clipboard = LocalClipboardManager.current
    val strings = LocalStudioStrings.current
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val ledgerState by viewModel.rebelsLedgerState.collectAsStateWithLifecycle()
    val rewardedStatus by AdMobController.rewardedStatus.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        AdMobController.initializeIfEnabled(context)
        AdMobController.preloadRewardedAd(context)
    }

    val profile = (profileState as? DataUiState.Success)?.data
    val balance = profile?.rebelsBalance ?: 100L
    val streakCount = profile?.streakCount ?: 1L
    val bestStreak = profile?.bestStreak ?: streakCount
    val lastStreakRewardDate = profile?.lastStreakRewardDate
    val lastStreakBonusRebels = profile?.lastStreakBonusRebels ?: 0L
    val myCode = profile?.referralCode.orEmpty().ifBlank { "TP-STUDIO" }
    val referredBy = profile?.referredBy
    var inviteInput by rememberSaveable { mutableStateOf("") }
    var walletTab by rememberSaveable { mutableIntStateOf(0) }
    var ledgerFilter by rememberSaveable { mutableStateOf("ALL") }

    val ledgerEntries = (ledgerState as? DataUiState.Success)?.data.orEmpty()
    val totalEarned = remember(ledgerEntries) {
        ledgerEntries.filter { it.delta > 0L }.sumOf { it.delta }
    }
    val totalSpent = remember(ledgerEntries) {
        ledgerEntries.filter { it.delta < 0L }.sumOf { -it.delta }
    }
    val filteredLedger = remember(ledgerEntries, ledgerFilter) {
        when (ledgerFilter) {
            "SPEND" -> ledgerEntries.filter { it.delta < 0L }
            "CREDIT" -> ledgerEntries.filter { it.delta > 0L }
            else -> ledgerEntries
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            val tabs = listOf("Wallet & Earn", "Rebels Ledger (${ledgerEntries.size})")
            tabs.forEachIndexed { index, label ->
                SegmentedButton(
                    selected = walletTab == index,
                    onClick = { walletTab = index },
                    shape = SegmentedButtonDefaults.itemShape(index, tabs.size),
                    modifier = Modifier.testTag("wallet_tab_$index")
                ) {
                    Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        if (walletTab == 1) {
            RebelsLedgerTabContent(
                balance = balance,
                totalEarned = totalEarned,
                totalSpent = totalSpent,
                ledgerState = ledgerState,
                filteredLedger = filteredLedger,
                selectedFilter = ledgerFilter,
                onSelectFilter = { ledgerFilter = it }
            )
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)
                                    )
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "${strings.rebelsLabel.uppercase()} BALANCE",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = "$balance ${strings.rebelsLabel}",
                                        style = MaterialTheme.typography.headlineLarge,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "100 starter • +15..100 daily streak • +250 ad • +500 referral",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                RebelsCoinVector(size = 48.dp)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SuccessMint.copy(alpha = 0.16f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("Total Earned", style = MaterialTheme.typography.labelSmall, color = SuccessMint)
                                        Text("+$totalEarned R", style = MaterialTheme.typography.titleMedium, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, color = SuccessMint)
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ErrorCoral.copy(alpha = 0.16f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("Total Spent", style = MaterialTheme.typography.labelSmall, color = ErrorCoral)
                                        Text("-$totalSpent R", style = MaterialTheme.typography.titleMedium, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, color = ErrorCoral)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                DailyStreakBonusCard(
                    streakCount = streakCount,
                    bestStreak = bestStreak,
                    lastStreakRewardDate = lastStreakRewardDate,
                    lastStreakBonusRebels = lastStreakBonusRebels,
                    onClaimClick = {
                        viewModel.claimDailyStreakBonus {
                            onShowToast("Today's daily streak bonus is already claimed. Come back tomorrow!")
                        }
                    }
                )
            }

            if (ledgerEntries.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Text("Recent Rebels Activity", style = MaterialTheme.typography.titleMedium)
                                }
                                TextButton(onClick = { walletTab = 1 }) {
                                    Text("Full Ledger (${ledgerEntries.size})")
                                }
                            }
                            ledgerEntries.take(3).forEach { entry ->
                                LedgerEntryCompactRow(entry = entry)
                            }
                        }
                    }
                }
            }

            item {
                val statusMessage = when {
                    !AdConfig.ADS_ENABLED -> "Rewarded video ads are currently disabled."
                    rewardedStatus == RewardedAdStatus.READY -> "Video ready! Watch the full video ad to earn +250 Rebels."
                    rewardedStatus == RewardedAdStatus.LOADING -> "Loading rewarded video ad in background..."
                    rewardedStatus == RewardedAdStatus.FAILED -> "Rewarded video is currently unavailable. Tap below to retry."
                    else -> "Preparing rewarded video ad (+250 Rebels)..."
                }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Rewarded Video Ad", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = statusMessage,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Button(
                            onClick = {
                                AdMobController.showRewardedAd(
                                    activity = activity,
                                    onRewardEarned = {
                                        viewModel.awardVideoAdRebels { next ->
                                            onShowToast("+250 Rebels earned! Balance: $next")
                                        }
                                    },
                                    onDisabledOrUnavailable = { msg ->
                                        onShowToast(msg)
                                    }
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("watch_ad_rebels_button")
                        ) {
                            if (rewardedStatus == RewardedAdStatus.LOADING) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.size(8.dp))
                                Text("Loading Video Ad...")
                            } else {
                                Icon(Icons.Rounded.PlayCircle, contentDescription = null)
                                Spacer(Modifier.size(8.dp))
                                Text(strings.watchVideoAdCta)
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Refer & Earn +500 Rebels", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Share your invite code or enter a creator friend's code once for 500 Rebels.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Your Code", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(myCode, style = MaterialTheme.typography.titleMedium, fontFamily = JetBrainsMonoFamily)
                                }
                                Row {
                                    IconButton(onClick = {
                                        clipboard.setText(AnnotatedString(myCode))
                                        onShowToast("Copied referral code $myCode")
                                    }) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Referral Code")
                                    }
                                    IconButton(onClick = {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, "Join me on Texpark AI and claim 500 Rebels with referral code $myCode!")
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, strings.shareReferralCta))
                                    }) {
                                        Icon(Icons.Rounded.Share, contentDescription = strings.shareReferralCta)
                                    }
                                }
                            }
                        }

                        if (!referredBy.isNullOrBlank()) {
                            Text(
                                text = "Referral bonus redeemed with code: $referredBy (+500 Rebels)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        } else {
                            OutlinedTextField(
                                value = inviteInput,
                                onValueChange = { inviteInput = it.uppercase() },
                                label = { Text("Enter Friend's Referral Code") },
                                placeholder = { Text("TP-XXXXXX") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("referral_code_input")
                            )
                            OutlinedButton(
                                onClick = {
                                    viewModel.claimReferralCode(inviteInput) { next ->
                                        inviteInput = ""
                                        onShowToast("+500 Rebels credited! Balance: $next")
                                    }
                                },
                                enabled = inviteInput.isNotBlank(),
                                modifier = Modifier.fillMaxWidth().testTag("claim_referral_button")
                            ) {
                                Text(strings.claimReferralCta)
                            }
                        }
                    }
                }
            }

            item {
                Text("Studio Pricing (Low Rebels)", style = MaterialTheme.typography.titleMedium)
            }

            val priceRows = listOf(
                "Texpark AI Chat" to ToolCostCatalog.TEXPARK_CHAT_COST,
                "Texpark All-in-One Translator" to ToolCostCatalog.TEXPARK_TRANSLATE_COST,
                "Google Fonts Copy / Save Style" to ToolCostCatalog.FONTS_COPY_COST,
                "Typography Card Gallery Save" to ToolCostCatalog.FONTS_GALLERY_SAVE_COST,
                "Typography Card PNG Export" to ToolCostCatalog.FONTS_CARD_EXPORT_COST,
                "Symbols Vault Copy" to ToolCostCatalog.SYMBOLS_COPY_COST,
                "Notes Vault Save" to ToolCostCatalog.NOTES_SAVE_COST,
                "Gallery Project Save" to ToolCostCatalog.GALLERY_SAVE_COST
            )

            items(priceRows, key = { it.first }) { (label, cost) ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(label, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "$cost Rebels",
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = JetBrainsMonoFamily,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RebelsLedgerTabContent(
    balance: Long,
    totalEarned: Long,
    totalSpent: Long,
    ledgerState: DataUiState<List<RebelsLedgerEntry>>,
    filteredLedger: List<RebelsLedgerEntry>,
    selectedFilter: String,
    onSelectFilter: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val filters = listOf(
                "ALL" to "All Activity",
                "SPEND" to "Deductions (-$totalSpent R)",
                "CREDIT" to "Credits (+$totalEarned R)"
            )
            items(filters, key = { it.first }) { (key, label) ->
                FilterChip(
                    selected = selectedFilter == key,
                    onClick = { onSelectFilter(key) },
                    label = { Text(label) },
                    modifier = Modifier.testTag("ledger_filter_${key.lowercase()}")
                )
            }
        }

        when (ledgerState) {
            is DataUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Loading Rebels Ledger...", style = MaterialTheme.typography.bodyLarge)
            }
            is DataUiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp)) {
                Text(ledgerState.message, color = MaterialTheme.colorScheme.error)
            }
            is DataUiState.Success -> {
                if (filteredLedger.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(40.dp))
                                Text("No Rebels Transactions Yet", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Current Balance: $balance Rebels. Every chat, translation, font copy, symbol copy, note save, or reward is logged here.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredLedger, key = { it.id }) { entry ->
                            RebelsLedgerCard(entry = entry)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LedgerEntryCompactRow(entry: RebelsLedgerEntry) {
    val isCredit = entry.delta > 0L
    val tint = if (isCredit) SuccessMint else ErrorCoral
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = entry.actionLabel,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = if (isCredit) "+${entry.delta} R" else "${entry.delta} R",
            style = MaterialTheme.typography.labelLarge,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            color = tint
        )
    }
}

@Composable
private fun RebelsLedgerCard(entry: RebelsLedgerEntry) {
    val isCredit = entry.delta > 0L
    val tint = if (isCredit) SuccessMint else ErrorCoral
    val timeLabel = remember(entry.createdAt) {
        entry.createdAt?.toDate()?.let {
            SimpleDateFormat("MMM d, hh:mm a", Locale.getDefault()).format(it)
        } ?: "Just now"
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ledger_entry_${entry.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = tint.copy(alpha = 0.16f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isCredit) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = entry.actionLabel,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${entry.toolType.replace('_', ' ')} • $timeLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isCredit) "+${entry.delta} R" else "${entry.delta} R",
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    color = tint
                )
                Text(
                    text = "Bal: ${entry.balanceAfter} R",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
