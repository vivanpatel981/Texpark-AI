package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ads.NativeAdCardSlot
import com.example.ads.NativeAdStyle
import com.example.ads.rememberNativeAdSlotStore
import com.example.ai.ToolCostCatalog
import com.example.i18n.LocalStudioStrings
import com.example.ui.components.CostPill
import com.example.viewmodel.StudioViewModel

data class CreatorToolTile(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val costRebels: Long = 0L
)

private val aiAndLanguageTools = listOf(
    CreatorToolTile("texpark_ai", "Texpark AI", "Texpark-7 vision chat & Markdown", Icons.Rounded.AutoAwesome, costRebels = ToolCostCatalog.TEXPARK_CHAT_COST),
    CreatorToolTile("translator", "Texpark Translator", "All-in-one AI translation & voice", Icons.Rounded.Translate, costRebels = ToolCostCatalog.TEXPARK_TRANSLATE_COST)
)

private val typographyAndSymbolsTools = listOf(
    CreatorToolTile("fonts", "Fonts Studio", "34 Google Fonts & 40 fancy styles", Icons.Rounded.FontDownload, costRebels = ToolCostCatalog.FONTS_COPY_COST),
    CreatorToolTile("symbols", "Symbols Vault", "200+ symbols styled with Google Fonts", Icons.Rounded.AutoAwesomeMosaic, costRebels = ToolCostCatalog.SYMBOLS_COPY_COST)
)

private val storageAndWorkspaceTools = listOf(
    CreatorToolTile("gallery", "Gallery & History", "Saved chats, projects & AI history", Icons.Rounded.Collections, costRebels = ToolCostCatalog.GALLERY_SAVE_COST),
    CreatorToolTile("notes", "Notes Vault", "Cloud-synced drafts & pins", Icons.AutoMirrored.Rounded.Notes, costRebels = ToolCostCatalog.NOTES_SAVE_COST),
    CreatorToolTile("wallet", "Rebels Wallet & Ledger", "Balance, rewards & deduction ledger", Icons.Rounded.Stars, costRebels = 0L),
    CreatorToolTile("profile", "Creator Profile", "Edit bio, avatar, stats & referrals", Icons.Rounded.Person, costRebels = 0L),
    CreatorToolTile("settings", "Studio Settings", "Theme color, language & account", Icons.Rounded.Settings, costRebels = 0L)
)

private val allToolsLookup = aiAndLanguageTools + typographyAndSymbolsTools + storageAndWorkspaceTools

@Composable
fun AllToolsScreen(
    viewModel: StudioViewModel,
    activeToolId: String?,
    fontsInitialSubTab: Int,
    userDisplayName: String,
    userEmail: String?,
    darkTheme: Boolean,
    themeAccent: String,
    appLanguage: String,
    rebelsBalance: Long,
    onSelectTool: (String?) -> Unit,
    onOpenTexparkAi: () -> Unit,
    onOpenGallery: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenWallet: () -> Unit,
    onSignOut: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val strings = LocalStudioStrings.current
    val nativeAdStore = rememberNativeAdSlotStore()

    if (activeToolId != null) {
        BackHandler { onSelectTool(null) }
        val activeMeta = allToolsLookup.firstOrNull { it.id == activeToolId }
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = { onSelectTool(null) }, modifier = Modifier.testTag("tool_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to All Tools")
                }
                if (activeMeta != null) {
                    Icon(activeMeta.icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(activeMeta.title, style = MaterialTheme.typography.titleLarge)
                        Text(activeMeta.subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    RebelsWalletPill(balance = rebelsBalance, onClick = onOpenWallet)
                }
            }

            when (activeToolId) {
                "translator" -> TexparkTranslatorView(
                    viewModel = viewModel,
                    onShowToast = onShowToast
                )
                "fonts" -> FontsStudioScreen(
                    viewModel = viewModel,
                    initialSubTab = fontsInitialSubTab,
                    onShowToast = onShowToast
                )
                "symbols" -> SymbolsStudioScreen(
                    viewModel = viewModel,
                    onShowToast = onShowToast
                )
                "wallet" -> RebelsWalletView(viewModel = viewModel, onShowToast = onShowToast)
                "notes" -> NotesVaultView(viewModel, onShowToast)
                "settings" -> StudioSettingsView(
                    viewModel = viewModel,
                    userDisplayName = userDisplayName,
                    userEmail = userEmail,
                    darkTheme = darkTheme,
                    themeAccent = themeAccent,
                    appLanguage = appLanguage,
                    rebelsBalance = rebelsBalance,
                    onOpenWallet = onOpenWallet,
                    onShowToast = onShowToast,
                    onSignOut = onSignOut
                )
            }
        }
        return
    }

    val handleTileClick: (String) -> Unit = { id ->
        when (id) {
            "texpark_ai" -> onOpenTexparkAi()
            "gallery" -> onOpenGallery()
            "profile" -> onOpenProfile()
            else -> onSelectTool(id)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = strings.allToolsTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = strings.allToolsSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            RebelsWalletPill(balance = rebelsBalance, onClick = onOpenWallet)
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 158.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Texpark AI & Translation",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Texpark-7 vision chat & all-in-one translator",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(aiAndLanguageTools, key = { it.id }) { tool ->
                ToolDirectoryCard(
                    tool = tool,
                    onClick = { handleTileClick(tool.id) }
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    modifier = Modifier.padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Typography & Symbols",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "34 Google Fonts & Unicode Symbols in dedicated studios",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(typographyAndSymbolsTools, key = { it.id }) { tool ->
                ToolDirectoryCard(
                    tool = tool,
                    onClick = { handleTileClick(tool.id) }
                )
            }

            item(key = "all_tools_native_ad", span = { GridItemSpan(maxLineSpan) }) {
                NativeAdCardSlot(
                    style = NativeAdStyle.ALL_TOOLS,
                    slotKey = "all_tools_directory",
                    store = nativeAdStore,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    modifier = Modifier.padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Account, Ledger & Workspace",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Creator profile, Rebels ledger, gallery, notes & settings",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(storageAndWorkspaceTools, key = { it.id }) { tool ->
                ToolDirectoryCard(
                    tool = tool,
                    onClick = { handleTileClick(tool.id) }
                )
            }
        }
    }
}

@Composable
private fun ToolDirectoryCard(
    tool: CreatorToolTile,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tool_tile_${tool.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = tool.icon,
                            contentDescription = tool.title,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                if (tool.costRebels > 0L) {
                    CostPill(costRebels = tool.costRebels)
                }
            }
            Text(tool.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(tool.subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
