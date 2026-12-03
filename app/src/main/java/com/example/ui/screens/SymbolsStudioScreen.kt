package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.ToolCostCatalog
import com.example.fonts.FancyTextEngine
import com.example.ui.components.CostPill
import com.example.ui.theme.StudioFonts
import com.example.ui.theme.fontByKey
import com.example.viewmodel.StudioViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SymbolsStudioScreen(
    viewModel: StudioViewModel,
    onShowToast: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var fontSearchQuery by rememberSaveable { mutableStateOf("") }
    var selectedGroupId by rememberSaveable { mutableStateOf("ALL") }
    var selectedFontKey by rememberSaveable { mutableStateOf("space_grotesk") }
    var comboTray by rememberSaveable { mutableStateOf("") }

    val activeFont = fontByKey(selectedFontKey)
    val matchingFonts = remember(fontSearchQuery) {
        val q = fontSearchQuery.trim()
        if (q.isBlank()) StudioFonts
        else StudioFonts.filter {
            it.displayName.contains(q, ignoreCase = true) ||
                it.category.contains(q, ignoreCase = true)
        }
    }

    val groups = FancyTextEngine.symbolGroups
    val totalSymbols = remember { groups.sumOf { it.symbols.size } }

    val visibleGroups = remember(selectedGroupId, searchQuery) {
        val q = searchQuery.trim()
        groups.mapNotNull { group ->
            if (selectedGroupId != "ALL" && group.id != selectedGroupId) return@mapNotNull null
            if (q.isBlank()) {
                group
            } else {
                val titleMatches = group.title.contains(q, ignoreCase = true)
                val matchingSymbols = if (titleMatches) group.symbols
                else group.symbols.filter { it.contains(q, ignoreCase = true) }
                if (matchingSymbols.isEmpty()) null else group.copy(symbols = matchingSymbols)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FontDownload,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "$totalSymbols symbols • Font: ${activeFont.displayName}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                CostPill(costRebels = ToolCostCatalog.SYMBOLS_COPY_COST)
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search symbols (stars, arrows, dividers...)") },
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
                    .testTag("symbols_search_input")
            )

            OutlinedTextField(
                value = fontSearchQuery,
                onValueChange = { fontSearchQuery = it },
                placeholder = { Text("Search ${StudioFonts.size} Google Fonts for symbols...") },
                leadingIcon = { Icon(Icons.Rounded.FontDownload, contentDescription = null) },
                trailingIcon = {
                    if (fontSearchQuery.isNotEmpty()) {
                        IconButton(onClick = { fontSearchQuery = "" }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear Font Search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("symbols_font_search_input")
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(matchingFonts, key = { "sym_font_${it.key}" }) { font ->
                    FilterChip(
                        selected = font.key == selectedFontKey,
                        onClick = { selectedFontKey = font.key },
                        label = {
                            Text(
                                text = font.displayName,
                                fontFamily = font.family
                            )
                        }
                    )
                }
            }

            if (comboTray.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Symbol Combo Tray (${activeFont.displayName})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            IconButton(
                                onClick = { comboTray = "" },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Clear Tray", modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(
                            text = comboTray,
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = activeFont.family,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.trySpendToolRebels(
                                        cost = ToolCostCatalog.SYMBOLS_COPY_COST,
                                        actionLabel = "Symbols Vault: Copy Combo (${activeFont.displayName})",
                                        toolType = "SYMBOLS_TRAY"
                                    ) {
                                        clipboard.setText(AnnotatedString(comboTray))
                                        onShowToast("Copied symbol combo (${ToolCostCatalog.SYMBOLS_COPY_COST} R)")
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copy (${ToolCostCatalog.SYMBOLS_COPY_COST} R)")
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.trySpendToolRebels(
                                        cost = ToolCostCatalog.NOTES_SAVE_COST,
                                        actionLabel = "Symbols Vault: Save Combo to Notes",
                                        toolType = "SYMBOLS_NOTES"
                                    ) {
                                        viewModel.saveNote(
                                            "Symbol Combo (${activeFont.displayName})",
                                            comboTray,
                                            "symbols_vault"
                                        )
                                        onShowToast("Saved symbol combo (${ToolCostCatalog.NOTES_SAVE_COST} R)")
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save (${ToolCostCatalog.NOTES_SAVE_COST} R)")
                            }
                        }
                    }
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedGroupId == "ALL",
                    onClick = { selectedGroupId = "ALL" },
                    label = { Text("All ($totalSymbols)") },
                    modifier = Modifier.testTag("symbols_filter_all")
                )
            }
            items(groups, key = { "chip_${it.id}" }) { group ->
                FilterChip(
                    selected = selectedGroupId == group.id,
                    onClick = { selectedGroupId = group.id },
                    label = { Text(group.title) },
                    modifier = Modifier.testTag("symbols_filter_${group.id}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (visibleGroups.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No symbol groups match \"$searchQuery\". Try searching \"stars\", \"arrows\", or \"dividers\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(visibleGroups, key = { it.id }) { group ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = group.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = "${group.symbols.size} • ${ToolCostCatalog.SYMBOLS_COPY_COST} R/copy",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                group.symbols.forEach { sym ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.clickable {
                                            viewModel.trySpendToolRebels(
                                                cost = ToolCostCatalog.SYMBOLS_COPY_COST,
                                                actionLabel = "Symbols Vault: Copy $sym (${activeFont.displayName})",
                                                toolType = "SYMBOLS_COPY"
                                            ) {
                                                clipboard.setText(AnnotatedString(sym))
                                                comboTray = if (comboTray.isEmpty()) sym else "$comboTray $sym"
                                                onShowToast("Copied $sym (${ToolCostCatalog.SYMBOLS_COPY_COST} R)")
                                            }
                                        }
                                    ) {
                                        Text(
                                            text = sym,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontFamily = activeFont.family,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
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
}
