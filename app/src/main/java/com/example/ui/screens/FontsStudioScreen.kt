package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.ToolCostCatalog
import com.example.data.CustomFontStyle
import com.example.data.GalleryCategory
import com.example.data.TextAlignmentOption
import com.example.fonts.FancyCategory
import com.example.fonts.FancyTextEngine
import com.example.media.CardImageExporter
import com.example.media.GalleryPayloadCodec
import com.example.ui.components.CostPill
import com.example.ui.theme.CuratedPairings
import com.example.ui.theme.StudioCardPalettes
import com.example.ui.theme.StudioFonts
import com.example.ui.theme.fontByKey
import com.example.ui.theme.paletteByKey
import com.example.viewmodel.DataUiState
import com.example.viewmodel.StudioViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun FontsStudioScreen(
    viewModel: StudioViewModel,
    initialSubTab: Int,
    onShowToast: (String) -> Unit
) {
    var selectedTab by rememberSaveable(initialSubTab) { mutableStateOf(initialSubTab.coerceIn(0, 1)) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val tabs = listOf("Google Fonts (${StudioFonts.size})", "Fancy Text")
                tabs.forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        shape = SegmentedButtonDefaults.itemShape(index, tabs.size),
                        modifier = Modifier.testTag("fonts_subtab_$index")
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> GoogleFontsAndPairingTab(viewModel = viewModel, onShowToast = onShowToast)
            else -> FancyTextTab(viewModel = viewModel, onShowToast = onShowToast)
        }
    }
}

@Composable
private fun FancyTextTab(
    viewModel: StudioViewModel,
    onShowToast: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var inputText by rememberSaveable { mutableStateOf("Texpark AI Studio 2026") }
    var styleSearch by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf(FancyCategory.ALL) }
    var selectedGoogleFontKey by rememberSaveable { mutableStateOf("system_default") }
    val activeGoogleFont = remember(selectedGoogleFontKey) {
        StudioFonts.firstOrNull { it.key == selectedGoogleFontKey }
    }

    val transformed = remember(inputText, selectedCategory, styleSearch) {
        val q = styleSearch.trim()
        FancyTextEngine.transformAll(inputText).filter {
            val catMatch = selectedCategory == FancyCategory.ALL || it.category == selectedCategory
            val qMatch = q.isBlank() || it.name.contains(q, ignoreCase = true) || it.category.label.contains(q, ignoreCase = true)
            catMatch && qMatch
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                label = { Text("Type text to transform") },
                placeholder = { Text("Enter bio, caption, or headline...") },
                singleLine = false,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fancy_text_input")
            )
        }

        item {
            OutlinedTextField(
                value = styleSearch,
                onValueChange = { styleSearch = it },
                placeholder = { Text("Search fancy font style (e.g. Gothic, Script, Mono)...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (styleSearch.isNotEmpty()) {
                        IconButton(onClick = { styleSearch = "" }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear Search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fancy_search_input")
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FancyCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) }
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Google Font Style (${activeGoogleFont?.displayName ?: "System Default"})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedGoogleFontKey == "system_default",
                            onClick = { selectedGoogleFontKey = "system_default" },
                            label = { Text("Default") }
                        )
                    }
                    items(StudioFonts, key = { "fancy_gf_${it.key}" }) { font ->
                        FilterChip(
                            selected = selectedGoogleFontKey == font.key,
                            onClick = { selectedGoogleFontKey = font.key },
                            label = {
                                Text(
                                    text = font.displayName,
                                    fontFamily = font.family,
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${transformed.size} Unicode styles ready",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                CostPill(costRebels = ToolCostCatalog.FONTS_COPY_COST)
            }
        }

        items(transformed, key = { it.id }) { style ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = style.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = style.output,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = activeGoogleFont?.family
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = {
                            viewModel.trySpendToolRebels(
                                cost = ToolCostCatalog.NOTES_SAVE_COST,
                                actionLabel = "Fancy Fonts: Save ${style.name} to Notes",
                                toolType = "NOTES_SAVE"
                            ) {
                                viewModel.saveNote(
                                    title = "Fancy: ${style.name}",
                                    content = style.output,
                                    sourceTool = "fancy_fonts"
                                )
                                onShowToast("Saved to Notes Vault (${ToolCostCatalog.NOTES_SAVE_COST} R)")
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdd,
                            contentDescription = "Save to Notes",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            viewModel.trySpendToolRebels(
                                cost = ToolCostCatalog.FONTS_COPY_COST,
                                actionLabel = "Fancy Fonts: Copy ${style.name}",
                                toolType = "FONTS_COPY"
                            ) {
                                clipboard.setText(AnnotatedString(style.output))
                                viewModel.saveFancyHistory(style.name, inputText, style.output)
                                onShowToast("Copied ${style.name} (${ToolCostCatalog.FONTS_COPY_COST} R)")
                            }
                        },
                        modifier = Modifier.testTag("copy_fancy_${style.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy ${style.name}",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoogleFontsAndPairingTab(
    viewModel: StudioViewModel,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val stylesState by viewModel.customStylesState.collectAsStateWithLifecycle()

    var fontSearchQuery by rememberSaveable { mutableStateOf("") }
    var fontCategoryFilter by rememberSaveable { mutableStateOf("ALL") }
    var headline by rememberSaveable { mutableStateOf("Design With Intent") }
    var bodyText by rememberSaveable { mutableStateOf("Pair high-contrast geometric display typography with crisp humanist copy for mobile readers.") }
    var headingFontKey by rememberSaveable { mutableStateOf("space_grotesk") }
    var bodyFontKey by rememberSaveable { mutableStateOf("plus_jakarta_sans") }
    var paletteKey by rememberSaveable { mutableStateOf("indigo_cyan") }
    var fontSizeSp by rememberSaveable { mutableFloatStateOf(28f) }
    var letterSpacingSp by rememberSaveable { mutableFloatStateOf(0.5f) }
    var alignment by rememberSaveable { mutableStateOf(TextAlignmentOption.CENTER) }
    var styleName by rememberSaveable { mutableStateOf("Studio Hero Card") }

    val headFont = fontByKey(headingFontKey)
    val bodyFont = fontByKey(bodyFontKey)
    val palette = paletteByKey(paletteKey)
    val textAlign = when (alignment) {
        TextAlignmentOption.START -> TextAlign.Start
        TextAlignmentOption.CENTER -> TextAlign.Center
        TextAlignmentOption.END -> TextAlign.End
    }
    val savedStyles = (stylesState as? DataUiState.Success)?.data.orEmpty()

    val fontCategories = listOf("ALL" to "All", "Sans" to "Sans", "Serif" to "Serif", "Display" to "Display", "Mono" to "Mono", "Script" to "Script")
    val filteredFonts = remember(fontSearchQuery, fontCategoryFilter) {
        val q = fontSearchQuery.trim()
        StudioFonts.filter { font ->
            val matchesSearch = q.isBlank() ||
                font.displayName.contains(q, ignoreCase = true) ||
                font.category.contains(q, ignoreCase = true)
            val matchesCat = fontCategoryFilter == "ALL" || font.category.contains(fontCategoryFilter, ignoreCase = true)
            matchesSearch && matchesCat
        }
    }

    val filteredPairings = remember(fontSearchQuery) {
        val q = fontSearchQuery.trim()
        if (q.isBlank()) CuratedPairings
        else CuratedPairings.filter { pair ->
            pair.name.contains(q, ignoreCase = true) ||
                pair.vibe.contains(q, ignoreCase = true) ||
                fontByKey(pair.headingKey).displayName.contains(q, ignoreCase = true) ||
                fontByKey(pair.bodyKey).displayName.contains(q, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = fontSearchQuery,
                    onValueChange = { fontSearchQuery = it },
                    placeholder = { Text("Search ${StudioFonts.size} Google Fonts by name or style...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (fontSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { fontSearchQuery = "" }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Clear Search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fonts_search_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(fontCategories) { (key, label) ->
                        FilterChip(
                            selected = fontCategoryFilter == key,
                            onClick = { fontCategoryFilter = key },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(palette.startColor, palette.endColor)))
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = when (alignment) {
                        TextAlignmentOption.START -> Alignment.Start
                        TextAlignmentOption.CENTER -> Alignment.CenterHorizontally
                        TextAlignmentOption.END -> Alignment.End
                    },
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "${headFont.displayName} + ${bodyFont.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentColor
                    )
                    Text(
                        text = headline.ifBlank { "Your Headline" },
                        fontFamily = headFont.family,
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * 1.2f).sp,
                        letterSpacing = letterSpacingSp.sp,
                        color = palette.textColor,
                        textAlign = textAlign,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = bodyText.ifBlank { "Supporting body copy preview." },
                        fontFamily = bodyFont.family,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = palette.textColor.copy(alpha = 0.88f),
                        textAlign = textAlign,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            viewModel.trySpendToolRebels(
                                cost = ToolCostCatalog.FONTS_STYLE_SAVE_COST,
                                actionLabel = "Fonts Studio: Save Pairing (${headFont.displayName})",
                                toolType = "FONTS_SAVE"
                            ) {
                                viewModel.saveCustomStyle(
                                    CustomFontStyle(
                                        name = styleName.ifBlank { "${headFont.displayName} Mix" },
                                        headingFontKey = headingFontKey,
                                        bodyFontKey = bodyFontKey,
                                        fontSizeSp = fontSizeSp.toLong(),
                                        letterSpacingSp = letterSpacingSp.toDouble(),
                                        paletteKey = paletteKey,
                                        alignment = alignment.name,
                                        sampleText = headline
                                    )
                                )
                                onShowToast("Saved font pairing (${ToolCostCatalog.FONTS_STYLE_SAVE_COST} R)")
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("save_font_style_button")
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Save (${ToolCostCatalog.FONTS_STYLE_SAVE_COST} R)")
                    }
                    Button(
                        onClick = {
                            viewModel.trySpendToolRebels(
                                cost = ToolCostCatalog.FONTS_CARD_EXPORT_COST,
                                actionLabel = "Fonts Studio: Export PNG Card (${headFont.displayName})",
                                toolType = "FONTS_EXPORT"
                            ) {
                                scope.launch {
                                    val bmp = withContext(Dispatchers.Default) {
                                        CardImageExporter.renderTypographyCard(
                                            context = context,
                                            headline = headline,
                                            body = bodyText,
                                            headingFontKey = headingFontKey,
                                            bodyFontKey = bodyFontKey,
                                            palette = palette,
                                            fontSizeSp = fontSizeSp,
                                            letterSpacingSp = letterSpacingSp
                                        )
                                    }
                                    try {
                                        CardImageExporter.shareBitmapAsync(context, bmp, styleName)
                                    } finally {
                                        bmp.recycle()
                                    }
                                }
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("export_font_card_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Export (${ToolCostCatalog.FONTS_CARD_EXPORT_COST} R)")
                    }
                }

                OutlinedButton(
                    onClick = {
                        viewModel.trySpendToolRebels(
                            cost = ToolCostCatalog.FONTS_GALLERY_SAVE_COST,
                            actionLabel = "Fonts Studio: Save Card to Gallery",
                            toolType = "FONTS_GALLERY"
                        ) {
                            scope.launch {
                                val thumb = withContext(Dispatchers.Default) {
                                    val bmp = CardImageExporter.renderTypographyCard(
                                        context = context,
                                        headline = headline,
                                        body = bodyText,
                                        headingFontKey = headingFontKey,
                                        bodyFontKey = bodyFontKey,
                                        palette = palette,
                                        fontSizeSp = fontSizeSp,
                                        letterSpacingSp = letterSpacingSp
                                    )
                                    try {
                                        GalleryPayloadCodec.encodeBitmapThumbnail(bmp)
                                    } finally {
                                        bmp.recycle()
                                    }
                                }
                                viewModel.saveCustomGalleryAsset(
                                    title = styleName.ifBlank { headline.take(40).ifBlank { "Typography Design" } },
                                    category = GalleryCategory.DESIGN,
                                    folderName = "Social Cards",
                                    previewText = "${headFont.displayName} + ${bodyFont.displayName}: $headline",
                                    thumbnailBase64 = thumb,
                                    sourceForge = "FONTS_STUDIO"
                                ) {
                                    onShowToast("Saved Card to Gallery (${ToolCostCatalog.FONTS_GALLERY_SAVE_COST} R)")
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("save_font_to_gallery_button")
                ) {
                    Icon(Icons.Rounded.Collections, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Save Card to Cloud Gallery (${ToolCostCatalog.FONTS_GALLERY_SAVE_COST} R)")
                }
            }
        }

        if (filteredPairings.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Curated Studio Pairings (${filteredPairings.size})", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(filteredPairings, key = { it.id }) { pair ->
                            val active = pair.headingKey == headingFontKey && pair.bodyKey == bodyFontKey
                            Card(
                                modifier = Modifier
                                    .clickable {
                                        headingFontKey = pair.headingKey
                                        bodyFontKey = pair.bodyKey
                                        styleName = pair.name
                                    }
                                    .then(
                                        if (active) Modifier.border(1.5.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(16.dp))
                                        else Modifier
                                    ),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(pair.name, style = MaterialTheme.typography.titleMedium)
                                    Text(pair.vibe, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Google Fonts Directory (${filteredFonts.size}/${StudioFonts.size})",
                    style = MaterialTheme.typography.titleMedium
                )
                CostPill(costRebels = ToolCostCatalog.FONTS_COPY_COST)
            }
        }

        if (filteredFonts.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No Google Fonts match \"$fontSearchQuery\".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(filteredFonts, key = { "gfont_${it.key}" }) { font ->
                val isHeading = font.key == headingFontKey
                val isBody = font.key == bodyFontKey
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isHeading || isBody) Modifier.border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(font.displayName, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                                Text(font.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { headingFontKey = font.key }) {
                                    if (isHeading) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text("Heading")
                                    } else {
                                        Text("Use Heading")
                                    }
                                }
                                TextButton(onClick = { bodyFontKey = font.key }) {
                                    if (isBody) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text("Body")
                                    } else {
                                        Text("Use Body")
                                    }
                                }
                                IconButton(onClick = {
                                    viewModel.trySpendToolRebels(
                                        cost = ToolCostCatalog.FONTS_COPY_COST,
                                        actionLabel = "Google Font Copy: ${font.displayName}",
                                        toolType = "GOOGLE_FONTS"
                                    ) {
                                        val copySample = "${font.displayName} (${font.category}): $headline"
                                        clipboard.setText(AnnotatedString(copySample))
                                        onShowToast("Copied ${font.displayName} specimen (${ToolCostCatalog.FONTS_COPY_COST} R)")
                                    }
                                }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Font Specimen", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        Text(
                            text = headline.ifBlank { "Sphinx of black quartz, judge my vow" },
                            fontFamily = font.family,
                            fontSize = 20.sp,
                            lineHeight = 26.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = styleName,
                    onValueChange = { styleName = it },
                    label = { Text("Preset Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = headline,
                    onValueChange = { headline = it },
                    label = { Text("Heading Text") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bodyText,
                    onValueChange = { bodyText = it },
                    label = { Text("Body Text") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Size: ${fontSizeSp.toInt()} sp", style = MaterialTheme.typography.labelLarge)
                    Slider(value = fontSizeSp, onValueChange = { fontSizeSp = it }, valueRange = 16f..48f)

                    Text("Letter Spacing: ${"%.1f".format(letterSpacingSp)} sp", style = MaterialTheme.typography.labelLarge)
                    Slider(value = letterSpacingSp, onValueChange = { letterSpacingSp = it }, valueRange = -2f..10f)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Alignment", style = MaterialTheme.typography.labelLarge)
                        Row {
                            IconButton(onClick = { alignment = TextAlignmentOption.START }) {
                                Icon(Icons.AutoMirrored.Rounded.FormatAlignLeft, "Align Left", tint = if (alignment == TextAlignmentOption.START) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { alignment = TextAlignmentOption.CENTER }) {
                                Icon(Icons.Rounded.FormatAlignCenter, "Align Center", tint = if (alignment == TextAlignmentOption.CENTER) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { alignment = TextAlignmentOption.END }) {
                                Icon(Icons.AutoMirrored.Rounded.FormatAlignRight, "Align Right", tint = if (alignment == TextAlignmentOption.END) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    Text("Card Palette", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        StudioCardPalettes.forEach { pal ->
                            val selected = pal.key == paletteKey
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(pal.startColor, pal.endColor)))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                                        shape = CircleShape
                                    )
                                    .clickable { paletteKey = pal.key },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = pal.label, tint = pal.accentColor, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        if (savedStyles.isNotEmpty()) {
            item {
                Text("Saved Cloud Styles", style = MaterialTheme.typography.titleMedium)
            }
            items(savedStyles, key = { it.id }) { saved ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth().clickable {
                        styleName = saved.name
                        headingFontKey = saved.headingFontKey
                        bodyFontKey = saved.bodyFontKey
                        fontSizeSp = saved.fontSizeSp.toFloat()
                        letterSpacingSp = saved.letterSpacingSp.toFloat()
                        paletteKey = saved.paletteKey
                        alignment = TextAlignmentOption.fromRaw(saved.alignment)
                        if (saved.sampleText.isNotBlank()) headline = saved.sampleText
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(saved.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${fontByKey(saved.headingFontKey).displayName} + ${fontByKey(saved.bodyFontKey).displayName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        IconButton(onClick = { viewModel.deleteCustomStyle(saved.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Style")
                        }
                    }
                }
            }
        }
    }
}
