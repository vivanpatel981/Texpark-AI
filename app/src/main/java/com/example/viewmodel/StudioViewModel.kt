package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.AiRepository
import com.example.ai.TexparkBusyException
import com.example.analytics.StudioAnalytics
import com.example.ai.ToolCostCatalog
import com.example.ai.TranslatorLanguage
import com.example.ai.TranslatorTone
import com.example.ai.TranslatorUiState
import com.example.crash.StudioCrashlytics
import com.example.firebase.isLikelyAppCheckError
import com.example.data.ChatMessageDoc
import com.example.data.ChatThread
import com.example.data.CustomFontStyle
import com.example.data.DailyStreakRewardResult
import com.example.data.GalleryAsset
import com.example.data.GalleryCategory
import com.example.data.GenerationHistoryItem
import com.example.data.RebelsLedgerEntry
import com.example.data.StudioNote
import com.example.data.StudioRepository
import com.example.data.UserProfile
import com.example.media.SpeechPlayer
import com.example.media.SpeechPlayerState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

data class OmniChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val imageBitmap: Bitmap? = null,
    val hasImageAttachment: Boolean = false
)

private data class StreamingChatOverlay(
    val threadId: String?,
    val id: String,
    val text: String,
    val pendingUserMessage: OmniChatMessage? = null,
    val pendingUserTempId: String? = null,
    val persistedAiDocId: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class StudioViewModel(
    private val repository: StudioRepository,
    private val aiRepository: AiRepository,
    private val speechPlayer: SpeechPlayer,
    val currentUserId: String
) : ViewModel() {

    companion object {
        private const val TAG = "StudioViewModel"
        private const val STOP_TIMEOUT_MS = 5000L

        fun provideFactory(appContext: Context, userId: String): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val context = appContext.applicationContext
                    StudioCrashlytics.init(context)
                    StudioAnalytics.init(context)
                    StudioViewModel(
                        repository = StudioRepository(context),
                        aiRepository = AiRepository(),
                        speechPlayer = SpeechPlayer(context),
                        currentUserId = userId
                    )
                }
            }
    }

    private fun <T> Flow<T>.toDataState(initial: DataUiState<T> = DataUiState.Loading): StateFlow<DataUiState<T>> =
        this.map<T, DataUiState<T>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Stream error", rootError)
                StudioCrashlytics.recordNonFatal("FirestoreStream", rootError)
                emit(DataUiState.Error(rootError.localizedMessage ?: "Cloud sync error"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = initial
            )

    val profileState: StateFlow<DataUiState<UserProfile?>> =
        repository.observeProfile(currentUserId).toDataState()

    val galleryState: StateFlow<DataUiState<List<GalleryAsset>>> =
        repository.observeGallery(currentUserId).toDataState()

    val notesState: StateFlow<DataUiState<List<StudioNote>>> =
        repository.observeNotes(currentUserId).toDataState()

    val customStylesState: StateFlow<DataUiState<List<CustomFontStyle>>> =
        repository.observeCustomStyles(currentUserId).toDataState()

    val historyState: StateFlow<DataUiState<List<GenerationHistoryItem>>> =
        repository.observeHistory(currentUserId).toDataState()

    val rebelsLedgerState: StateFlow<DataUiState<List<RebelsLedgerEntry>>> =
        repository.observeRebelsLedger(currentUserId).toDataState()

    val chatThreadsState: StateFlow<DataUiState<List<ChatThread>>> =
        repository.observeChatThreads(currentUserId).toDataState()

    val speechState: StateFlow<SpeechPlayerState> = speechPlayer.state

    private val _activeChatThreadId = MutableStateFlow<String?>(null)
    val activeChatThreadId: StateFlow<String?> = _activeChatThreadId.asStateFlow()

    private val _localFallbackMessages = MutableStateFlow<List<OmniChatMessage>>(emptyList())
    private val _streamingOverlay = MutableStateFlow<StreamingChatOverlay?>(null)
    private val _sessionImageBitmaps = MutableStateFlow<Map<String, Bitmap>>(emptyMap())

    private val persistedThreadMessages: StateFlow<List<ChatMessageDoc>> =
        _activeChatThreadId
            .flatMapLatest { threadId ->
                if (threadId.isNullOrBlank()) {
                    flowOf(emptyList())
                } else {
                    repository.observeChatMessages(currentUserId, threadId)
                        .catch { error ->
                            if (error is CancellationException) throw error
                            Log.w(TAG, "Realtime chat messages stream error", error)
                            emit(emptyList())
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val omniMessages: StateFlow<List<OmniChatMessage>> =
        combine(
            _activeChatThreadId,
            persistedThreadMessages,
            _localFallbackMessages,
            _streamingOverlay,
            _sessionImageBitmaps
        ) { threadId, persisted, localFallback, overlay, bitmaps ->
            val base = if (threadId.isNullOrBlank()) {
                localFallback
            } else {
                persisted.map { doc ->
                    OmniChatMessage(
                        id = doc.id,
                        isUser = doc.role == "user",
                        text = doc.text,
                        imageBitmap = bitmaps[doc.id],
                        hasImageAttachment = doc.hasImage
                    )
                }
            }

            if (overlay == null || overlay.threadId != threadId) {
                base
            } else {
                val withPendingUser = if (overlay.pendingUserMessage != null &&
                    base.none { it.id == overlay.pendingUserMessage.id }
                ) {
                    base + overlay.pendingUserMessage
                } else {
                    base
                }
                val alreadyPersistedAi = overlay.persistedAiDocId != null &&
                    withPendingUser.any { it.id == overlay.persistedAiDocId }
                if (alreadyPersistedAi) {
                    withPendingUser
                } else {
                    withPendingUser + OmniChatMessage(
                        id = overlay.id,
                        isUser = false,
                        text = overlay.text
                    )
                }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    private val _omniStreaming = MutableStateFlow(false)
    val omniStreaming: StateFlow<Boolean> = _omniStreaming.asStateFlow()

    private val _omniError = MutableStateFlow<String?>(null)
    val omniError: StateFlow<String?> = _omniError.asStateFlow()

    private val _translationState = MutableStateFlow<TranslatorUiState>(TranslatorUiState.Idle)
    val translationState: StateFlow<TranslatorUiState> = _translationState.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    private val _insufficientRebelsNeeded = MutableStateFlow<Long?>(null)
    val insufficientRebelsNeeded: StateFlow<Long?> = _insufficientRebelsNeeded.asStateFlow()

    private val _dailyStreakReward = MutableStateFlow<DailyStreakRewardResult?>(null)
    val dailyStreakReward: StateFlow<DailyStreakRewardResult?> = _dailyStreakReward.asStateFlow()

    private var activeOmniJob: Job? = null
    private var activeTranslateJob: Job? = null

    fun clearActionError() {
        _actionError.value = null
    }

    fun clearInsufficientRebels() {
        _insufficientRebelsNeeded.value = null
    }

    fun dismissDailyStreakReward() {
        _dailyStreakReward.value = null
    }

    fun currentRebelsBalance(): Long =
        (profileState.value as? DataUiState.Success)?.data?.rebelsBalance ?: 100L

    fun syncUserProfile(displayName: String, photoUrl: String?) {
        viewModelScope.launch {
            repository.ensureUserProfile(displayName, photoUrl)
                .onSuccess { reward ->
                    if (reward != null) {
                        _dailyStreakReward.value = reward
                    }
                }
                .onFailure {
                    StudioCrashlytics.recordNonFatal("SyncUserProfile", it)
                    _actionError.value = it.localizedMessage ?: "Failed to sync profile."
                }
        }
    }

    fun claimDailyStreakBonus(onAlreadyClaimed: () -> Unit = {}) {
        viewModelScope.launch {
            repository.claimDailyStreakBonus()
                .onSuccess { reward ->
                    if (reward != null) {
                        _dailyStreakReward.value = reward
                    } else {
                        onAlreadyClaimed()
                    }
                }
                .onFailure { _actionError.value = it.localizedMessage ?: "Could not claim daily streak bonus." }
        }
    }

    fun updateUserProfileInfo(displayName: String, bio: String, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateUserProfileInfo(displayName, bio)
                .onSuccess { onSaved() }
                .onFailure { _actionError.value = it.localizedMessage ?: "Failed to update profile." }
        }
    }

    fun toggleDarkTheme(dark: Boolean) {
        viewModelScope.launch {
            repository.setDarkTheme(dark)
                .onFailure { _actionError.value = it.localizedMessage ?: "Failed to update theme." }
        }
    }

    fun setThemeAccent(accentKey: String) {
        viewModelScope.launch {
            repository.setThemeAccent(accentKey)
                .onFailure { _actionError.value = it.localizedMessage ?: "Failed to update theme color." }
        }
    }

    fun setAppLanguage(languageCode: String) {
        viewModelScope.launch {
            repository.setAppLanguage(languageCode)
                .onFailure { _actionError.value = it.localizedMessage ?: "Failed to update language." }
        }
    }

    fun awardVideoAdRebels(onSuccess: (Long) -> Unit) {
        viewModelScope.launch {
            repository.awardAdRebels()
                .onSuccess { onSuccess(it) }
                .onFailure {
                    StudioCrashlytics.recordNonFatal("RewardedAdCredit", it)
                    _actionError.value = it.localizedMessage ?: "Could not credit video reward."
                }
        }
    }

    fun claimReferralCode(code: String, onSuccess: (Long) -> Unit) {
        viewModelScope.launch {
            repository.claimReferralCode(code)
                .onSuccess { onSuccess(it) }
                .onFailure { _actionError.value = it.localizedMessage ?: "Referral claim failed." }
        }
    }

    fun trySpendToolRebels(
        cost: Long,
        actionLabel: String = "Studio Tool",
        toolType: String = "STUDIO",
        onAuthorized: () -> Unit
    ) {
        if (cost <= 0L) {
            onAuthorized()
            return
        }
        val balance = currentRebelsBalance()
        if (balance < cost) {
            _insufficientRebelsNeeded.value = cost
            return
        }
        viewModelScope.launch {
            repository.spendRebels(cost, actionLabel, toolType)
                .onSuccess { onAuthorized() }
                .onFailure {
                    _insufficientRebelsNeeded.value = cost
                }
        }
    }

    fun sendOmniMessage(
        prompt: String,
        image: Bitmap? = null,
        isStarterPrompt: Boolean = false
    ) {
        val clean = prompt.trim()
        if ((clean.isEmpty() && image == null) || _omniStreaming.value) return
        if (currentRebelsBalance() < ToolCostCatalog.TEXPARK_CHAT_COST) {
            _insufficientRebelsNeeded.value = ToolCostCatalog.TEXPARK_CHAT_COST
            return
        }
        activeOmniJob?.cancel()
        _omniError.value = null

        val displayPrompt = clean.ifEmpty { "Analyze this image." }
        val historyPrompt = if (image != null) "[Image] $displayPrompt" else displayPrompt
        val existingThreadId = _activeChatThreadId.value
        val existingMessages = omniMessages.value
        val priorHistory = existingMessages
            .filter { it.text.isNotBlank() }
            .map { (if (it.isUser) "user" else "model") to it.text }
        val priorFallback = if (existingThreadId.isNullOrBlank()) _localFallbackMessages.value else emptyList()

        val now = System.currentTimeMillis()
        val tempUserId = "u_$now"
        val tempAiId = "m_${now + 1}"
        val pendingUser = OmniChatMessage(
            id = tempUserId,
            isUser = true,
            text = displayPrompt,
            imageBitmap = image,
            hasImageAttachment = image != null
        )

        _streamingOverlay.value = StreamingChatOverlay(
            threadId = existingThreadId,
            id = tempAiId,
            text = "",
            pendingUserMessage = pendingUser,
            pendingUserTempId = tempUserId
        )
        _omniStreaming.value = true

        val startedAtMs = SystemClock.elapsedRealtime()
        StudioAnalytics.trackChatPromptSubmitted(
            hasImage = image != null,
            promptLength = displayPrompt.length,
            historyDepth = priorHistory.size,
            isStarterPrompt = isStarterPrompt
        )

        activeOmniJob = viewModelScope.launch {
            try {
                var targetThreadId = existingThreadId
                var nextSequence = if (targetThreadId.isNullOrBlank()) {
                    0L
                } else {
                    (persistedThreadMessages.value.maxOfOrNull { it.sequence } ?: -1L) + 1L
                }

                if (targetThreadId.isNullOrBlank()) {
                    val threadTitle = priorFallback.firstOrNull { it.isUser }?.text
                        ?.trim()
                        ?.ifBlank { displayPrompt }
                        ?: displayPrompt
                    val createdId = repository.createChatThread(
                        title = threadTitle.take(100),
                        preview = displayPrompt.take(140)
                    ).getOrNull()

                    if (!createdId.isNullOrBlank()) {
                        targetThreadId = createdId
                        for (legacyMsg in priorFallback) {
                            repository.appendChatMessage(
                                threadId = createdId,
                                role = if (legacyMsg.isUser) "user" else "model",
                                text = legacyMsg.text,
                                hasImage = legacyMsg.imageBitmap != null || legacyMsg.hasImageAttachment,
                                sequence = nextSequence++
                            )
                        }
                        _localFallbackMessages.value = emptyList()
                        _activeChatThreadId.value = createdId
                        _streamingOverlay.value = _streamingOverlay.value?.copy(threadId = createdId)
                    }
                }

                val userSequence = nextSequence
                if (!targetThreadId.isNullOrBlank()) {
                    val persistedUserId = repository.appendChatMessage(
                        threadId = targetThreadId,
                        role = "user",
                        text = displayPrompt,
                        hasImage = image != null,
                        sequence = userSequence
                    ).getOrNull()

                    if (!persistedUserId.isNullOrBlank()) {
                        if (image != null) {
                            _sessionImageBitmaps.value = _sessionImageBitmaps.value + (persistedUserId to image)
                        }
                        _streamingOverlay.value = _streamingOverlay.value?.copy(
                            pendingUserMessage = pendingUser.copy(id = persistedUserId)
                        )
                    }
                    repository.updateChatThreadSummary(
                        threadId = targetThreadId,
                        preview = displayPrompt.take(140),
                        messageCount = userSequence + 1L
                    )
                }

                var latest = ""
                aiRepository.streamTexparkChat(priorHistory, displayPrompt, image).collect { text ->
                    latest = text
                    _streamingOverlay.value = _streamingOverlay.value?.copy(text = text)
                }

                StudioAnalytics.trackChatResponseCompleted(
                    success = true,
                    latencyMs = SystemClock.elapsedRealtime() - startedAtMs,
                    responseLength = latest.length
                )

                if (!targetThreadId.isNullOrBlank()) {
                    val persistedAiId = repository.appendChatMessage(
                        threadId = targetThreadId,
                        role = "model",
                        text = latest.take(20000),
                        hasImage = false,
                        sequence = userSequence + 1L
                    ).getOrNull()

                    if (!persistedAiId.isNullOrBlank()) {
                        _streamingOverlay.value = _streamingOverlay.value?.copy(persistedAiDocId = persistedAiId)
                    }
                    repository.updateChatThreadSummary(
                        threadId = targetThreadId,
                        preview = latest.take(140),
                        messageCount = userSequence + 2L
                    )
                } else {
                    _localFallbackMessages.value = _localFallbackMessages.value +
                        pendingUser +
                        OmniChatMessage(id = tempAiId, isUser = false, text = latest)
                }

                _streamingOverlay.value = null
                repository.spendRebels(
                    cost = ToolCostCatalog.TEXPARK_CHAT_COST,
                    actionLabel = "Texpark AI Chat: ${historyPrompt.take(48)}",
                    toolType = "TEXPARK_AI_CHAT"
                )
                repository.addHistory("TEXPARK_CHAT", historyPrompt, latest.take(4000))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val errorCategory = when {
                    e is TexparkBusyException -> "busy_or_rate_limit"
                    isLikelyAppCheckError(e.message) -> "app_check"
                    else -> "other"
                }
                StudioAnalytics.trackChatResponseCompleted(
                    success = false,
                    latencyMs = SystemClock.elapsedRealtime() - startedAtMs,
                    responseLength = 0,
                    errorCategory = errorCategory
                )
                StudioCrashlytics.recordNonFatal(
                    tag = "TexparkChat",
                    throwable = e,
                    metadata = mapOf("error_category" to errorCategory, "has_image" to (image != null).toString())
                )
                _omniError.value = when {
                    e is TexparkBusyException -> e.message ?: AiRepository.FRIENDLY_BUSY_MESSAGE
                    isLikelyAppCheckError(e.message) -> "App Check verification is required before connecting to Texpark AI."
                    else -> AiRepository.FRIENDLY_BUSY_MESSAGE
                }
                val activeThreadNow = _activeChatThreadId.value
                if (activeThreadNow.isNullOrBlank()) {
                    val overlayUser = _streamingOverlay.value?.pendingUserMessage
                    if (overlayUser != null) {
                        _localFallbackMessages.value = _localFallbackMessages.value + overlayUser
                    }
                }
                _streamingOverlay.value = null
            } finally {
                _omniStreaming.value = false
            }
        }
    }

    fun selectChatThread(threadId: String) {
        if (threadId.isBlank()) return
        StudioAnalytics.trackChatAction("thread_selected")
        activeOmniJob?.cancel()
        _omniStreaming.value = false
        _omniError.value = null
        _streamingOverlay.value = null
        _localFallbackMessages.value = emptyList()
        _activeChatThreadId.value = threadId
    }

    fun deleteChatThread(threadId: String) {
        if (threadId.isBlank()) return
        StudioAnalytics.trackChatAction("thread_deleted")
        if (_activeChatThreadId.value == threadId) {
            activeOmniJob?.cancel()
            _omniStreaming.value = false
            _omniError.value = null
            _streamingOverlay.value = null
            _activeChatThreadId.value = null
        }
        viewModelScope.launch {
            repository.deleteChatThread(threadId)
                .onFailure { _actionError.value = it.localizedMessage ?: "Failed to delete chat thread." }
        }
    }

    fun clearOmniChat() {
        if (omniMessages.value.isNotEmpty()) {
            StudioAnalytics.trackChatAction("new_chat")
        }
        activeOmniJob?.cancel()
        _omniStreaming.value = false
        _omniError.value = null
        _streamingOverlay.value = null
        _localFallbackMessages.value = emptyList()
        _activeChatThreadId.value = null
    }

    fun loadChatFromHistory(prompt: String, reply: String) {
        StudioAnalytics.trackChatAction("history_resumed")
        activeOmniJob?.cancel()
        _omniStreaming.value = false
        _omniError.value = null
        _streamingOverlay.value = null
        _activeChatThreadId.value = null
        val now = System.currentTimeMillis()
        _localFallbackMessages.value = listOf(
            OmniChatMessage("u_hist_$now", true, prompt),
            OmniChatMessage("m_hist_${now + 1}", false, reply)
        )
    }

    fun translateText(
        text: String,
        sourceLang: TranslatorLanguage,
        targetLang: TranslatorLanguage,
        tone: TranslatorTone
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) {
            _translationState.value = TranslatorUiState.Error("Enter text to translate.")
            return
        }
        if (currentRebelsBalance() < ToolCostCatalog.TEXPARK_TRANSLATE_COST) {
            _insufficientRebelsNeeded.value = ToolCostCatalog.TEXPARK_TRANSLATE_COST
            return
        }

        activeTranslateJob?.cancel()
        speechPlayer.stop()

        val startedAtMs = SystemClock.elapsedRealtime()
        StudioAnalytics.trackTranslationSubmitted(
            sourceLanguageCode = sourceLang.code,
            targetLanguageCode = targetLang.code,
            tone = tone.name,
            inputLength = clean.length
        )

        activeTranslateJob = viewModelScope.launch {
            _translationState.value = TranslatorUiState.Loading("Translating to ${targetLang.name} with Texpark...")
            aiRepository.translateWithTexpark(
                text = clean,
                sourceLang = sourceLang,
                targetLang = targetLang,
                tone = tone
            ).onSuccess { spec ->
                StudioAnalytics.trackTranslationCompleted(
                    success = true,
                    sourceLanguageCode = sourceLang.code,
                    targetLanguageCode = targetLang.code,
                    detectedLanguage = spec.detectedLanguage,
                    tone = tone.name,
                    latencyMs = SystemClock.elapsedRealtime() - startedAtMs,
                    outputLength = spec.translatedText.length
                )
                repository.spendRebels(
                    cost = ToolCostCatalog.TEXPARK_TRANSLATE_COST,
                    actionLabel = "Texpark Translator (${targetLang.name})",
                    toolType = "TEXPARK_TRANSLATE"
                )
                _translationState.value = TranslatorUiState.Ready(spec)
                repository.addHistory(
                    toolType = "TEXPARK_TRANSLATE",
                    prompt = "${spec.detectedLanguage} -> ${spec.targetLanguage} (${tone.label}): ${clean.take(180)}",
                    summary = spec.translatedText.take(2500)
                )
            }.onFailure { err ->
                val errorCategory = when {
                    err is TexparkBusyException -> "busy_or_rate_limit"
                    isLikelyAppCheckError(err.message) -> "app_check"
                    else -> "other"
                }
                StudioAnalytics.trackTranslationCompleted(
                    success = false,
                    sourceLanguageCode = sourceLang.code,
                    targetLanguageCode = targetLang.code,
                    tone = tone.name,
                    latencyMs = SystemClock.elapsedRealtime() - startedAtMs,
                    errorCategory = errorCategory
                )
                StudioCrashlytics.recordNonFatal(
                    tag = "TexparkTranslator",
                    throwable = err,
                    metadata = mapOf(
                        "error_category" to errorCategory,
                        "target_language" to targetLang.code
                    )
                )
                val friendlyMsg = when {
                    err is TexparkBusyException -> err.message ?: AiRepository.FRIENDLY_BUSY_MESSAGE
                    isLikelyAppCheckError(err.message) -> "App Check verification is required before connecting to Texpark AI."
                    else -> AiRepository.FRIENDLY_BUSY_MESSAGE
                }
                _translationState.value = TranslatorUiState.Error(friendlyMsg)
            }
        }
    }

    fun resetTranslation() {
        activeTranslateJob?.cancel()
        speechPlayer.stop()
        _translationState.value = TranslatorUiState.Idle
    }

    fun saveCustomGalleryAsset(
        title: String,
        category: GalleryCategory,
        folderName: String,
        previewText: String,
        thumbnailBase64: String? = null,
        sourceForge: String = "CUSTOM_DESIGN",
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveGalleryAsset(
                title = title,
                assetCategory = category,
                sourceForge = sourceForge,
                folderName = folderName,
                prompt = previewText.take(200),
                previewText = previewText,
                thumbnailBase64 = thumbnailBase64
            ).onSuccess { onSaved() }
                .onFailure { _actionError.value = it.localizedMessage ?: "Failed to save Gallery item." }
        }
    }

    fun updateGalleryAsset(assetId: String, title: String, folderName: String) {
        viewModelScope.launch {
            repository.updateGalleryAsset(assetId, title, folderName)
                .onFailure { _actionError.value = it.localizedMessage ?: "Failed to organize item." }
        }
    }

    fun toggleGalleryFavorite(assetId: String, favorite: Boolean) {
        viewModelScope.launch {
            repository.toggleGalleryFavorite(assetId, favorite)
                .onFailure { _actionError.value = it.localizedMessage ?: "Failed to update favorite." }
        }
    }

    fun deleteGalleryAsset(assetId: String) {
        viewModelScope.launch {
            repository.deleteGalleryAsset(assetId)
                .onFailure { _actionError.value = it.localizedMessage ?: "Failed to delete item." }
        }
    }

    fun prepareSpeech() {
        speechPlayer.ensureInitialized()
    }

    fun speakText(
        text: String,
        languageTag: String? = null,
        pitch: Float = 1.0f,
        rate: Float = 1.0f
    ) {
        speechPlayer.speak(text, languageTag, pitch, rate)
    }

    fun stopSpeech() {
        speechPlayer.stop()
    }

    fun saveNote(title: String, content: String, sourceTool: String = "notes", noteId: String? = null, pinned: Boolean = false) {
        viewModelScope.launch {
            repository.saveNote(noteId = noteId, title = title, content = content, sourceTool = sourceTool, pinned = pinned)
                .onFailure { _actionError.value = it.localizedMessage ?: "Failed to save note." }
        }
    }

    fun toggleNotePin(noteId: String, pinned: Boolean) {
        viewModelScope.launch {
            repository.toggleNotePin(noteId, pinned)
                .onFailure { _actionError.value = it.localizedMessage ?: "Failed to update pin." }
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            repository.deleteNote(noteId)
                .onFailure { _actionError.value = it.localizedMessage ?: "Failed to delete note." }
        }
    }

    fun saveCustomStyle(style: CustomFontStyle) {
        viewModelScope.launch {
            repository.saveCustomStyle(style)
                .onFailure { _actionError.value = it.localizedMessage ?: "Failed to save font style." }
        }
    }

    fun deleteCustomStyle(styleId: String) {
        viewModelScope.launch {
            repository.deleteCustomStyle(styleId)
                .onFailure { _actionError.value = it.localizedMessage ?: "Failed to delete font style." }
        }
    }

    fun saveFancyHistory(styleName: String, input: String, output: String) {
        viewModelScope.launch {
            repository.addHistory("FANCY_FONT:$styleName", input, output)
                .onFailure { _actionError.value = it.localizedMessage ?: "Failed to record history." }
        }
    }

    fun toggleHistoryFavorite(id: String, favorite: Boolean) {
        viewModelScope.launch {
            repository.toggleHistoryFavorite(id, favorite)
                .onFailure { _actionError.value = it.localizedMessage ?: "Failed to update favorite." }
        }
    }

    fun deleteHistory(id: String) {
        viewModelScope.launch {
            repository.deleteHistory(id)
                .onFailure { _actionError.value = it.localizedMessage ?: "Failed to delete history." }
        }
    }

    override fun onCleared() {
        super.onCleared()
        speechPlayer.release()
    }
}
