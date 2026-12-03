package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ads.NativeAdCardSlot
import com.example.ads.NativeAdStyle
import com.example.ads.rememberNativeAdSlotStore
import com.example.ai.ToolCostCatalog
import com.example.data.GalleryAsset
import com.example.data.GalleryCategory
import com.example.data.GenerationHistoryItem
import com.example.i18n.LocalStudioStrings
import com.example.media.CardImageExporter
import com.example.media.GalleryPayloadCodec
import com.example.viewmodel.DataUiState
import com.example.viewmodel.StudioViewModel
import kotlinx.coroutines.launch

@Composable
fun GalleryScreen(
    viewModel: StudioViewModel,
    onOpenAiHub: () -> Unit,
    onOpenWallet: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val strings = LocalStudioStrings.current
    val clipboard = LocalClipboardManager.current
    val galleryState by viewModel.galleryState.collectAsStateWithLifecycle()
    val historyState by viewModel.historyState.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val rebelsBalance = (profileState as? DataUiState.Success)?.data?.rebelsBalance ?: 100L
    val nativeAdStore = rememberNativeAdSlotStore()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("ALL") }
    var selectedFolder by rememberSaveable { mutableStateOf("ALL") }
    var inspectedAsset by remember { mutableStateOf<GalleryAsset?>(null) }
    var inspectedHistory by remember { mutableStateOf<GenerationHistoryItem?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val allAssets = (galleryState as? DataUiState.Success)?.data.orEmpty()
    val allHistory = (historyState as? DataUiState.Success)?.data.orEmpty()
    val chatCount = remember(allHistory) {
        allHistory.count { it.toolType == "TEXPARK_CHAT" || it.toolType == "GEMINI_CHAT" }
    }
    val favCount = remember(allAssets, allHistory) {
        allAssets.count { it.favorite } + allHistory.count { it.favorite }
    }

    val folders = remember(allAssets) {
        (listOf("All Creations", "Social Cards", "Brand Assets", "Chat Exports") + allAssets.map { it.folderName })
            .distinct()
    }

    val filteredAssets = remember(allAssets, searchQuery, selectedCategory, selectedFolder) {
        if (selectedCategory == "CHATS" || selectedCategory == "HISTORY") {
            emptyList()
        } else {
            allAssets.filter { asset ->
                val matchCat = when (selectedCategory) {
                    "ALL", "PROJECTS" -> true
                    "FAVORITES" -> asset.favorite
                    else -> asset.assetCategory == selectedCategory
                }
                val matchFolder = selectedFolder == "ALL" || asset.folderName == selectedFolder
                val matchSearch = searchQuery.isBlank() ||
                    asset.title.contains(searchQuery, ignoreCase = true) ||
                    asset.previewText.contains(searchQuery, ignoreCase = true) ||
                    asset.folderName.contains(searchQuery, ignoreCase = true)
                matchCat && matchFolder && matchSearch
            }
        }
    }

    val filteredHistory = remember(allHistory, searchQuery, selectedCategory) {
        if (selectedCategory == "PROJECTS" ||
            selectedCategory == GalleryCategory.DESIGN.name ||
            selectedCategory == GalleryCategory.MEDIA.name ||
            selectedCategory == GalleryCategory.ASSET_3D.name
        ) {
            emptyList()
        } else {
            allHistory.filter { item ->
                val matchCat = when (selectedCategory) {
                    "ALL" -> true
                    "CHATS" -> item.toolType == "TEXPARK_CHAT" || item.toolType == "GEMINI_CHAT"
                    "HISTORY" -> item.toolType != "TEXPARK_CHAT" && item.toolType != "GEMINI_CHAT"
                    "FAVORITES" -> item.favorite
                    else -> true
                }
                val matchSearch = searchQuery.isBlank() ||
                    item.prompt.contains(searchQuery, ignoreCase = true) ||
                    item.summary.contains(searchQuery, ignoreCase = true) ||
                    historyToolLabel(item.toolType).contains(searchQuery, ignoreCase = true)
                matchCat && matchSearch
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("gallery_add_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Gallery Project")
            }
        }
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.galleryTitle, style = MaterialTheme.typography.headlineMedium)
                    Text(
                        strings.gallerySubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                RebelsWalletPill(balance = rebelsBalance, onClick = onOpenWallet)
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search chats, projects & history...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear Search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("gallery_search_input")
            )

            Spacer(Modifier.height(8.dp))

            val categoryFilters = listOf(
                "ALL" to "All (${allAssets.size + allHistory.size})",
                "CHATS" to "Chats ($chatCount)",
                "PROJECTS" to "Projects (${allAssets.size})",
                "HISTORY" to "History (${allHistory.size - chatCount})",
                "FAVORITES" to "Favorites ($favCount)"
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categoryFilters) { (key, label) ->
                    FilterChip(
                        selected = selectedCategory == key,
                        onClick = { selectedCategory = key },
                        label = { Text(label) },
                        modifier = Modifier.testTag("gallery_filter_${key.lowercase()}")
                    )
                }
            }

            if (selectedCategory == "ALL" || selectedCategory == "PROJECTS" || selectedCategory == "FAVORITES") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedFolder == "ALL",
                            onClick = { selectedFolder = "ALL" },
                            leadingIcon = { Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("All Folders") }
                        )
                    }
                    items(folders) { folder ->
                        FilterChip(
                            selected = selectedFolder == folder,
                            onClick = { selectedFolder = folder },
                            label = { Text(folder) }
                        )
                    }
                }
            }

            val isLoading = galleryState is DataUiState.Loading && historyState is DataUiState.Loading
            val errorMsg = (galleryState as? DataUiState.Error)?.message ?: (historyState as? DataUiState.Error)?.message

            when {
                isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Syncing Chats, Projects & History...", style = MaterialTheme.typography.bodyLarge)
                }
                errorMsg != null && allAssets.isEmpty() && allHistory.isEmpty() -> {
                    Box(Modifier.fillMaxSize().padding(16.dp)) {
                        Text(errorMsg, color = MaterialTheme.colorScheme.error)
                    }
                }
                filteredAssets.isEmpty() && filteredHistory.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Collections,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(strings.galleryEmptyTitle, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    strings.galleryEmptySubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(onClick = onOpenAiHub) {
                                    Text("Open Texpark AI")
                                }
                            }
                        }
                    }
                }
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 158.dp),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (filteredAssets.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Text(
                                    text = "Saved Projects (${filteredAssets.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            items(filteredAssets, key = { "asset_${it.id}" }) { asset ->
                                GalleryGridTile(
                                    asset = asset,
                                    onClick = { inspectedAsset = asset },
                                    onToggleFavorite = { viewModel.toggleGalleryFavorite(asset.id, !asset.favorite) }
                                )
                            }
                            item(key = "gallery_native_ad", span = { GridItemSpan(maxLineSpan) }) {
                                NativeAdCardSlot(
                                    style = NativeAdStyle.GALLERY,
                                    slotKey = "gallery_feed",
                                    store = nativeAdStore,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }

                        if (filteredHistory.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Text(
                                    text = if (selectedCategory == "CHATS") {
                                        "Saved Chats (${filteredHistory.size})"
                                    } else {
                                        "Chats & AI History (${filteredHistory.size})"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            items(
                                items = filteredHistory,
                                key = { "hist_${it.id}" },
                                span = { GridItemSpan(maxLineSpan) }
                            ) { item ->
                                HistoryStorageCard(
                                    item = item,
                                    onClick = { inspectedHistory = item },
                                    onResumeChat = if (item.toolType == "TEXPARK_CHAT" || item.toolType == "GEMINI_CHAT") {
                                        {
                                            viewModel.loadChatFromHistory(item.prompt, item.summary)
                                            onOpenAiHub()
                                        }
                                    } else {
                                        null
                                    },
                                    onToggleFavorite = { viewModel.toggleHistoryFavorite(item.id, !item.favorite) },
                                    onCopy = {
                                        clipboard.setText(AnnotatedString(item.summary.ifBlank { item.prompt }))
                                        onShowToast("Copied from Gallery & History")
                                    },
                                    onDelete = {
                                        viewModel.deleteHistory(item.id)
                                        onShowToast("Removed from Gallery & History")
                                    }
                                )
                            }
                            if (filteredAssets.isEmpty()) {
                                item(key = "gallery_native_ad", span = { GridItemSpan(maxLineSpan) }) {
                                    NativeAdCardSlot(
                                        style = NativeAdStyle.GALLERY,
                                        slotKey = "gallery_feed",
                                        store = nativeAdStore,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    inspectedAsset?.let { asset ->
        val liveAsset = allAssets.firstOrNull { it.id == asset.id } ?: asset
        GalleryDetailDialog(
            asset = liveAsset,
            folders = folders,
            viewModel = viewModel,
            onDismiss = { inspectedAsset = null },
            onShowToast = onShowToast
        )
    }

    inspectedHistory?.let { item ->
        val liveItem = allHistory.firstOrNull { it.id == item.id } ?: item
        HistoryDetailDialog(
            item = liveItem,
            onDismiss = { inspectedHistory = null },
            onResumeChat = if (liveItem.toolType == "TEXPARK_CHAT" || liveItem.toolType == "GEMINI_CHAT") {
                {
                    viewModel.loadChatFromHistory(liveItem.prompt, liveItem.summary)
                    inspectedHistory = null
                    onOpenAiHub()
                }
            } else {
                null
            },
            onSaveAsProject = {
                viewModel.trySpendToolRebels(
                    cost = ToolCostCatalog.GALLERY_SAVE_COST,
                    actionLabel = "Gallery: Save Chat as Project",
                    toolType = "GALLERY_SAVE"
                ) {
                    viewModel.saveCustomGalleryAsset(
                        title = liveItem.prompt.take(40).ifBlank { historyToolLabel(liveItem.toolType) },
                        category = GalleryCategory.DESIGN,
                        folderName = "Chat Exports",
                        previewText = liveItem.summary.ifBlank { liveItem.prompt },
                        sourceForge = liveItem.toolType
                    ) {
                        inspectedHistory = null
                        onShowToast("Saved as Gallery Project (${ToolCostCatalog.GALLERY_SAVE_COST} R)")
                    }
                }
            },
            onSaveNote = {
                viewModel.trySpendToolRebels(
                    cost = ToolCostCatalog.NOTES_SAVE_COST,
                    actionLabel = "Gallery: Save Item to Notes",
                    toolType = "NOTES_SAVE"
                ) {
                    viewModel.saveNote(
                        title = liveItem.prompt.take(40).ifBlank { historyToolLabel(liveItem.toolType) },
                        content = liveItem.summary.ifBlank { liveItem.prompt },
                        sourceTool = liveItem.toolType.lowercase()
                    )
                    onShowToast("Saved to Notes Vault (${ToolCostCatalog.NOTES_SAVE_COST} R)")
                }
            },
            onCopy = {
                clipboard.setText(AnnotatedString(liveItem.summary.ifBlank { liveItem.prompt }))
                onShowToast("Copied content")
            },
            onDelete = {
                viewModel.deleteHistory(liveItem.id)
                inspectedHistory = null
                onShowToast("Deleted item")
            }
        )
    }

    if (showCreateDialog) {
        CreateGalleryAssetDialog(
            folders = folders,
            onDismiss = { showCreateDialog = false },
            onCreate = { title, category, folder, body ->
                viewModel.trySpendToolRebels(
                    cost = ToolCostCatalog.GALLERY_SAVE_COST,
                    actionLabel = "Gallery: Save Project \"$title\"",
                    toolType = "GALLERY_SAVE"
                ) {
                    viewModel.saveCustomGalleryAsset(
                        title = title,
                        category = category,
                        folderName = folder,
                        previewText = body
                    ) {
                        showCreateDialog = false
                        onShowToast("Saved to Gallery (${ToolCostCatalog.GALLERY_SAVE_COST} R)")
                    }
                }
            }
        )
    }
}

private fun historyToolLabel(toolType: String): String = when {
    toolType == "TEXPARK_CHAT" || toolType == "GEMINI_CHAT" -> "Texpark AI Chat"
    toolType == "TEXPARK_TRANSLATE" || toolType == "GEMINI_TRANSLATE" -> "Texpark Translator"
    toolType.startsWith("FANCY_FONT:") -> toolType.removePrefix("FANCY_FONT:").ifBlank { "Fancy Font" }
    else -> toolType.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
}

private fun historyToolIcon(toolType: String): ImageVector = when {
    toolType == "TEXPARK_CHAT" || toolType == "GEMINI_CHAT" -> Icons.AutoMirrored.Rounded.Chat
    toolType == "TEXPARK_TRANSLATE" || toolType == "GEMINI_TRANSLATE" -> Icons.Rounded.Translate
    toolType.startsWith("FANCY_FONT:") -> Icons.Rounded.FontDownload
    else -> Icons.Rounded.History
}

@Composable
private fun HistoryStorageCard(
    item: GenerationHistoryItem,
    onClick: () -> Unit,
    onResumeChat: (() -> Unit)?,
    onToggleFavorite: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("gallery_history_card_${item.id}")
            .clickable(onClick = onClick)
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
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = historyToolIcon(item.toolType),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = historyToolLabel(item.toolType),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleFavorite, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = if (item.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (item.favorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onCopy, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (item.prompt.isNotBlank()) {
                Text(
                    text = item.prompt,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (item.summary.isNotBlank()) {
                Text(
                    text = item.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (onResumeChat != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onResumeChat) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Open in Texpark AI")
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryDetailDialog(
    item: GenerationHistoryItem,
    onDismiss: () -> Unit,
    onResumeChat: (() -> Unit)?,
    onSaveAsProject: () -> Unit,
    onSaveNote: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(historyToolIcon(item.toolType), contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text(historyToolLabel(item.toolType), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (item.prompt.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Prompt", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            Text(item.prompt, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                if (item.summary.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Output", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            Text(item.summary, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onCopy, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Copy")
                    }
                    OutlinedButton(onClick = onSaveNote, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Note (${ToolCostCatalog.NOTES_SAVE_COST} R)")
                    }
                }
                OutlinedButton(onClick = onSaveAsProject, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Collections, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Save as Gallery Project (${ToolCostCatalog.GALLERY_SAVE_COST} R)")
                }
            }
        },
        confirmButton = {
            if (onResumeChat != null) {
                Button(onClick = onResumeChat) {
                    Text("Continue Chat")
                }
            } else {
                Button(onClick = onDismiss) {
                    Text("Done")
                }
            }
        },
        dismissButton = {
            Row {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}

@Composable
private fun GalleryGridTile(
    asset: GalleryAsset,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val thumb = remember(asset.thumbnailBase64) {
        GalleryPayloadCodec.decodeBitmapThumbnail(asset.thumbnailBase64)
    }
    val category = GalleryCategory.fromRaw(asset.assetCategory)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("gallery_card_${asset.id}")
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.18f)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (thumb != null) {
                    Image(
                        bitmap = thumb.asImageBitmap(),
                        contentDescription = asset.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    GalleryGraphicPreview(asset = asset)
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                ) {
                    Icon(
                        imageVector = if (asset.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (asset.favorite) MaterialTheme.colorScheme.secondary else Color.White.copy(alpha = 0.85f)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = Color.Black.copy(alpha = 0.56f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = category.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = asset.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${asset.folderName} • ${asset.sourceForge}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun GalleryGraphicPreview(asset: GalleryAsset) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val icon = when (GalleryCategory.fromRaw(asset.assetCategory)) {
        GalleryCategory.ASSET_3D -> Icons.Rounded.ViewInAr
        GalleryCategory.MEDIA -> when {
            asset.sourceForge.contains("VIDEO") -> Icons.Rounded.Animation
            asset.sourceForge.contains("MUSIC") || asset.sourceForge.contains("SFX") -> Icons.Rounded.MusicNote
            else -> Icons.Rounded.Image
        }
        GalleryCategory.DESIGN -> when {
            asset.sourceForge.contains("CODE") -> Icons.Rounded.Code
            else -> Icons.Rounded.DashboardCustomize
        }
    }
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 28.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(primary.copy(alpha = 0.14f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(secondary.copy(alpha = 0.14f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = secondary,
            modifier = Modifier.size(40.dp)
        )
    }
}

@Composable
private fun GalleryDetailDialog(
    asset: GalleryAsset,
    folders: List<String>,
    viewModel: StudioViewModel,
    onDismiss: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var editTitle by remember(asset.id) { mutableStateOf(asset.title) }
    var editFolder by remember(asset.id) { mutableStateOf(asset.folderName) }

    val thumb = remember(asset.thumbnailBase64) { GalleryPayloadCodec.decodeBitmapThumbnail(asset.thumbnailBase64) }
    val model3D = remember(asset.payloadJson) { GalleryPayloadCodec.decodeModel3D(asset.payloadJson) }
    val animation = remember(asset.payloadJson) { GalleryPayloadCodec.decodeAnimation(asset.payloadJson) }
    val uiLayout = remember(asset.payloadJson) { GalleryPayloadCodec.decodeUiLayout(asset.payloadJson) }
    val miniApp = remember(asset.payloadJson) { GalleryPayloadCodec.decodeInteractiveApp(asset.payloadJson) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(asset.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when {
                    thumb != null -> {
                        Image(
                            bitmap = thumb.asImageBitmap(),
                            contentDescription = asset.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                        )
                        OutlinedButton(
                            onClick = { scope.launch { CardImageExporter.shareBitmapAsync(context, thumb, asset.title) } },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null)
                            Spacer(Modifier.size(6.dp))
                            Text("Share Image")
                        }
                    }
                    model3D != null -> {
                        Model3DViewerCard(spec = model3D, onCopyObj = { obj ->
                            clipboard.setText(AnnotatedString(obj))
                            onShowToast("Copied .OBJ 3D mesh")
                        })
                    }
                    animation != null -> {
                        AnimationPlayerCard(spec = animation, onSaveNote = {
                            viewModel.saveNote(animation.title, asset.previewText, "gallery_motion")
                            onShowToast("Saved storyboard to Notes")
                        })
                    }
                    uiLayout != null -> {
                        SandboxedWebPreviewCard(
                            title = uiLayout.title,
                            subtitle = uiLayout.summary,
                            htmlContent = uiLayout.htmlPreview,
                            secondaryCode = uiLayout.composeSnippet.ifBlank { uiLayout.htmlPreview },
                            secondaryCodeLabel = "UI Code",
                            onCopy = {
                                clipboard.setText(AnnotatedString(it))
                                onShowToast("Copied UI code")
                            }
                        )
                    }
                    miniApp != null -> {
                        SandboxedWebPreviewCard(
                            title = miniApp.title,
                            subtitle = miniApp.instructions,
                            htmlContent = miniApp.htmlApp,
                            secondaryCode = miniApp.htmlApp,
                            secondaryCodeLabel = "HTML5 App",
                            onCopy = {
                                clipboard.setText(AnnotatedString(it))
                                onShowToast("Copied App code")
                            }
                        )
                    }
                }

                if (asset.previewText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(asset.previewText, style = MaterialTheme.typography.bodyMedium)
                            Row {
                                TextButton(onClick = {
                                    clipboard.setText(AnnotatedString(asset.previewText))
                                    onShowToast("Copied content")
                                }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("Copy")
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = editTitle,
                    onValueChange = { editTitle = it },
                    label = { Text("Rename Project") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = editFolder,
                    onValueChange = { editFolder = it },
                    label = { Text("Folder / Collection") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(folders) { folder ->
                        FilterChip(
                            selected = editFolder == folder,
                            onClick = { editFolder = folder },
                            label = { Text(folder) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                viewModel.updateGalleryAsset(asset.id, editTitle, editFolder)
                onShowToast("Gallery project updated")
                onDismiss()
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            Row {
                IconButton(onClick = {
                    viewModel.deleteGalleryAsset(asset.id)
                    onShowToast("Removed from Gallery")
                    onDismiss()
                }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Project", tint = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}

@Composable
private fun CreateGalleryAssetDialog(
    folders: List<String>,
    onDismiss: () -> Unit,
    onCreate: (String, GalleryCategory, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(GalleryCategory.DESIGN) }
    var folder by remember { mutableStateOf("All Creations") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save New Gallery Project") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Project Title") }, singleLine = true)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GalleryCategory.entries) { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label) })
                    }
                }
                OutlinedTextField(value = folder, onValueChange = { folder = it }, label = { Text("Folder") }, singleLine = true)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(folders) { f ->
                        FilterChip(selected = folder == f, onClick = { folder = f }, label = { Text(f) })
                    }
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Project Spec / Prompt") }, minLines = 3)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(title.ifBlank { "Studio Project" }, category, folder.ifBlank { "All Creations" }, notes)
                }
            ) {
                Text("Save (${ToolCostCatalog.GALLERY_SAVE_COST} R)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
