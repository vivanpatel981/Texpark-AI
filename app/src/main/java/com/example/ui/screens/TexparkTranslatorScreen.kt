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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ads.NativeAdCardSlot
import com.example.ads.NativeAdStyle
import com.example.ai.AutoDetectLanguage
import com.example.ai.SupportedTranslatorLanguages
import com.example.ai.ToolCostCatalog
import com.example.analytics.StudioAnalytics
import com.example.ai.TranslatorLanguage
import com.example.ai.TranslatorTone
import com.example.ai.TranslatorUiState
import com.example.ai.findTranslatorLanguageByName
import com.example.ai.translatorLanguageByCode
import com.example.firebase.isLikelyAppCheckError
import com.example.ui.components.AppCheckDiagnosticCard
import com.example.ui.components.CostPill
import com.example.viewmodel.DataUiState
import com.example.viewmodel.StudioViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TexparkTranslatorView(
    viewModel: StudioViewModel,
    onShowToast: (String) -> Unit
) {
    val translationState by viewModel.translationState.collectAsStateWithLifecycle()
    val speechState by viewModel.speechState.collectAsStateWithLifecycle()
    val historyState by viewModel.historyState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(Unit) {
        StudioAnalytics.trackScreenView("texpark_translator", "TexparkTranslatorScreen")
        viewModel.prepareSpeech()
    }

    var sourceCode by rememberSaveable { mutableStateOf(AutoDetectLanguage.code) }
    var targetCode by rememberSaveable { mutableStateOf("es") }
    var selectedToneName by rememberSaveable { mutableStateOf(TranslatorTone.NATURAL.name) }
    var sourceText by rememberSaveable { mutableStateOf("") }
    var pickingForSource by remember { mutableStateOf<Boolean?>(null) }

    val sourceLang = translatorLanguageByCode(sourceCode)
    val targetLang = translatorLanguageByCode(targetCode)
    val selectedTone = TranslatorTone.entries.firstOrNull { it.name == selectedToneName } ?: TranslatorTone.NATURAL
    val recentTranslations = remember(historyState) {
        (historyState as? DataUiState.Success)?.data
            ?.filter { it.toolType == "TEXPARK_TRANSLATE" || it.toolType == "GEMINI_TRANSLATE" }
            ?.take(6)
            .orEmpty()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "All-in-One Texpark Translator",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        CostPill(costRebels = ToolCostCatalog.TEXPARK_TRANSLATE_COST)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LanguageSelectorButton(
                            label = "From",
                            language = sourceLang,
                            onClick = { pickingForSource = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("translator_source_lang_button")
                        )

                        IconButton(
                            onClick = {
                                val resolvedSource = if (sourceCode == AutoDetectLanguage.code) {
                                    val detected = (translationState as? TranslatorUiState.Ready)?.spec?.detectedLanguage
                                    findTranslatorLanguageByName(detected.orEmpty())
                                } else {
                                    sourceLang
                                }
                                if (resolvedSource != null && resolvedSource.code != targetCode) {
                                    val oldTarget = targetCode
                                    targetCode = resolvedSource.code
                                    sourceCode = oldTarget
                                    val readySpec = (translationState as? TranslatorUiState.Ready)?.spec
                                    if (readySpec != null) {
                                        sourceText = readySpec.translatedText
                                    }
                                    StudioAnalytics.trackTranslatorAction("swap_languages", targetCode)
                                } else {
                                    onShowToast("Pick a specific source language to swap")
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("translator_swap_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = "Swap Languages",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }

                        LanguageSelectorButton(
                            label = "To",
                            language = targetLang,
                            onClick = { pickingForSource = false },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("translator_target_lang_button")
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Tone & Style",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(TranslatorTone.entries) { tone ->
                                FilterChip(
                                    selected = tone == selectedTone,
                                    onClick = { selectedToneName = tone.name },
                                    label = { Text(tone.label) },
                                    modifier = Modifier.testTag("translator_tone_${tone.name.lowercase()}")
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = sourceText,
                        onValueChange = { sourceText = it },
                        label = { Text("Text to translate") },
                        placeholder = { Text("Enter phrase, paragraph, or message...") },
                        minLines = 3,
                        maxLines = 7,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("translator_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = {
                                val clipText = clipboard.getText()?.text.orEmpty()
                                if (clipText.isNotBlank()) {
                                    sourceText = clipText
                                } else {
                                    onShowToast("Clipboard is empty")
                                }
                            }) {
                                Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Paste")
                            }
                            if (sourceText.isNotBlank()) {
                                TextButton(onClick = {
                                    sourceText = ""
                                    viewModel.resetTranslation()
                                }) {
                                    Icon(Icons.Rounded.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Clear")
                                }
                            }
                        }
                        Text(
                            text = "${sourceText.length} chars",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.translateText(
                                text = sourceText,
                                sourceLang = sourceLang,
                                targetLang = targetLang,
                                tone = selectedTone
                            )
                        },
                        enabled = translationState !is TranslatorUiState.Loading && sourceText.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("translate_submit_button")
                    ) {
                        if (translationState is TranslatorUiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Translating...")
                        } else {
                            Icon(Icons.Rounded.Translate, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Translate with Texpark (${ToolCostCatalog.TEXPARK_TRANSLATE_COST} R)")
                        }
                    }
                }
            }
        }

        when (val state = translationState) {
            is TranslatorUiState.Idle -> item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Try a Quick Phrase",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        val samples = listOf(
                            "Good morning! Welcome to our Texpark creative workspace.",
                            "Where can I find the best coffee nearby?",
                            "Thank you for collaborating with us on this launch."
                        )
                        samples.forEach { sample ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        sourceText = sample
                                        StudioAnalytics.trackTranslatorAction("quick_sample_selected")
                                    }
                            ) {
                                Text(
                                    text = sample,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            is TranslatorUiState.Loading -> item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(state.statusText, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            is TranslatorUiState.Ready -> item {
                val spec = state.spec
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.testTag("translation_result_card")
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
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "${spec.detectedLanguage} -> ${spec.targetLanguage}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = spec.tone.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Row {
                                IconButton(
                                    onClick = {
                                        if (speechState.speaking) viewModel.stopSpeech()
                                        else {
                                            StudioAnalytics.trackTranslatorAction("tts_played", spec.targetTtsTag)
                                            viewModel.speakText(spec.translatedText, spec.targetTtsTag)
                                        }
                                    },
                                    enabled = speechState.ready,
                                    modifier = Modifier.testTag("translator_speak_button")
                                ) {
                                    Icon(
                                        imageVector = if (speechState.speaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = if (speechState.speaking) "Stop Voice" else "Listen",
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(spec.translatedText))
                                        StudioAnalytics.trackTranslatorAction("copy_translation", targetCode)
                                        onShowToast("Copied translation")
                                    },
                                    modifier = Modifier.testTag("translator_copy_button")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Translation")
                                }
                                IconButton(
                                    onClick = {
                                        val noteBody = buildString {
                                            appendLine("${spec.detectedLanguage} -> ${spec.targetLanguage} (${spec.tone.label})")
                                            appendLine()
                                            appendLine("Original: ${spec.sourceText}")
                                            appendLine("Translation: ${spec.translatedText}")
                                            if (spec.pronunciation.isNotBlank()) {
                                                appendLine("Pronunciation: ${spec.pronunciation}")
                                            }
                                            if (spec.usageNote.isNotBlank()) {
                                                appendLine("Note: ${spec.usageNote}")
                                            }
                                        }
                                        viewModel.trySpendToolRebels(
                                            cost = ToolCostCatalog.NOTES_SAVE_COST,
                                            actionLabel = "Translator: Save ${spec.targetLanguage} to Notes",
                                            toolType = "NOTES_SAVE"
                                        ) {
                                            viewModel.saveNote(
                                                title = "${spec.targetLanguage}: ${spec.translatedText.take(36)}",
                                                content = noteBody.trim(),
                                                sourceTool = "texpark_translator"
                                            )
                                            StudioAnalytics.trackTranslatorAction("save_note", targetCode)
                                            onShowToast("Saved translation to Notes (${ToolCostCatalog.NOTES_SAVE_COST} R)")
                                        }
                                    },
                                    modifier = Modifier.testTag("translator_save_note_button")
                                ) {
                                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save to Notes")
                                }
                            }
                        }

                        Text(
                            text = spec.translatedText,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (spec.pronunciation.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Pronunciation: ${spec.pronunciation}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontStyle = FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        speechState.error?.let { ttsErr ->
                            Text(
                                text = ttsErr,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (spec.alternatives.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Alternative Phrasings (tap to copy)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    spec.alternatives.forEach { alt ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier.clickable {
                                                clipboard.setText(AnnotatedString(alt))
                                                StudioAnalytics.trackTranslatorAction("copy_alternative", targetCode)
                                                onShowToast("Copied alternative phrasing")
                                            }
                                        ) {
                                            Text(
                                                text = alt,
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (spec.usageNote.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = spec.usageNote,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            is TranslatorUiState.Error -> item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                    if (isLikelyAppCheckError(state.message)) {
                        AppCheckDiagnosticCard(
                            highlightedAsError = true,
                            onShowToast = onShowToast
                        )
                    }
                }
            }
        }

        if (recentTranslations.isNotEmpty()) {
            item {
                Text(
                    text = "Recent Translations",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            items(recentTranslations, key = { it.id }) { item ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            StudioAnalytics.trackTranslatorAction("history_item_copied")
                            clipboard.setText(AnnotatedString(item.summary))
                            onShowToast("Copied saved translation")
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = item.prompt,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        item {
            NativeAdCardSlot(
                style = NativeAdStyle.ALL_TOOLS,
                slotKey = "translator_bottom"
            )
        }
    }

    pickingForSource?.let { isSource ->
        val options = if (isSource) listOf(AutoDetectLanguage) + SupportedTranslatorLanguages
        else SupportedTranslatorLanguages
        val activeCode = if (isSource) sourceCode else targetCode
        LanguagePickerDialog(
            title = if (isSource) "Select Source Language" else "Select Target Language",
            languages = options,
            selectedCode = activeCode,
            onSelect = { chosen ->
                if (isSource) sourceCode = chosen.code else targetCode = chosen.code
                pickingForSource = null
            },
            onDismiss = { pickingForSource = null }
        )
    }
}

@Composable
private fun LanguageSelectorButton(
    label: String,
    language: TranslatorLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = language.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Choose $label Language",
                tint = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun LanguagePickerDialog(
    title: String,
    languages: List<TranslatorLanguage>,
    selectedCode: String,
    onSelect: (TranslatorLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, languages) {
        if (query.isBlank()) languages
        else languages.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.nativeName.contains(query, ignoreCase = true) ||
                it.code.contains(query, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search language") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filtered, key = { it.code }) { lang ->
                        val selected = lang.code == selectedCode
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(lang) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(lang.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "${lang.nativeName} (${lang.code.uppercase()})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
