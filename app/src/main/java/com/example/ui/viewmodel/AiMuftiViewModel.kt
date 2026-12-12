package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.content.CuratedMuftiKnowledgeEngine
import com.example.data.content.IslamicKnowledgeLibrary
import com.example.data.firebase.LearningRepository
import com.example.data.firebase.VaultAndNoticeRepository
import com.example.data.firebase.unwrapFirestoreThrowable
import com.example.data.model.AiChatMessage
import com.example.data.model.AiChatSession
import com.example.data.model.AiMuftiContext
import com.example.data.model.BookmarkItem
import com.example.data.model.DailyHadith
import com.example.data.model.Lesson
import com.example.data.model.ProphetStory
import com.example.data.model.QuizQuestion
import com.example.data.model.UiState
import com.example.data.remote.AiMuftiService
import com.example.localization.AppLanguage
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class AiMuftiMode {
    ASK,
    HADITHS,
    STORIES,
    QUIZ
}

@OptIn(ExperimentalCoroutinesApi::class)
class AiMuftiViewModel(
    private val currentUserId: String,
    private val learningRepository: LearningRepository,
    private val vaultRepository: VaultAndNoticeRepository,
    private val aiMuftiService: AiMuftiService
) : ViewModel() {

    val isLiveAiAvailable: Boolean = aiMuftiService.isConfigured()

    val sessionsState: StateFlow<UiState<List<AiChatSession>>> =
        vaultRepository.observeAiChatSessions(currentUserId)
            .map<List<AiChatSession>, UiState<List<AiChatSession>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreThrowable(error)
                emit(UiState.Error(root.localizedMessage ?: "Failed to load chat history"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _activeSessionId = MutableStateFlow<String?>(null)
    val activeSessionId: StateFlow<String?> = _activeSessionId.asStateFlow()

    // Local in-memory messages for instant optimistic display & seamless offline fallback
    private val _localMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())

    private val firestoreMessagesFlow = _activeSessionId.flatMapLatest { sessionId ->
        if (sessionId.isNullOrBlank()) {
            flowOf(emptyList())
        } else {
            vaultRepository.observeAiChatMessages(sessionId, currentUserId)
                .catch { error ->
                    Log.w("AiMuftiVM", "Error loading messages", unwrapFirestoreThrowable(error))
                    emit(emptyList())
                }
        }
    }

    val messagesState: StateFlow<List<AiChatMessage>> =
        combine(firestoreMessagesFlow, _localMessages) { remote, local ->
            if (remote.isEmpty()) {
                local
            } else if (local.isEmpty()) {
                remote
            } else {
                val remoteFingerprints = remote.map { "${it.sender}|${it.text.take(80)}" }.toSet()
                val unsyncedLocal = local.filter { "${it.sender}|${it.text.take(80)}" !in remoteFingerprints }
                remote + unsyncedLocal
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _activeMode = MutableStateFlow(AiMuftiMode.ASK)
    val activeMode: StateFlow<AiMuftiMode> = _activeMode.asStateFlow()

    private val _pendingContext = MutableStateFlow<AiMuftiContext?>(null)
    val pendingContext: StateFlow<AiMuftiContext?> = _pendingContext.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _followUpSuggestions = MutableStateFlow<List<String>>(emptyList())
    val followUpSuggestions: StateFlow<List<String>> = _followUpSuggestions.asStateFlow()

    private val _savedMessageIds = MutableStateFlow<Set<String>>(emptySet())
    val savedMessageIds: StateFlow<Set<String>> = _savedMessageIds.asStateFlow()

    val firestoreHadiths: StateFlow<List<DailyHadith>> =
        learningRepository.observeDailyHadiths(includeInactive = false)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val firestoreStories: StateFlow<List<ProphetStory>> =
        learningRepository.observeProphetStories(includeInactive = false)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val availableStories: StateFlow<List<ProphetStory>> =
        firestoreStories.map { remote ->
            val merged = mutableListOf<ProphetStory>()
            val seenNames = mutableSetOf<String>()
            (remote + IslamicKnowledgeLibrary.getAllProphetStories()).forEach { s ->
                val key = s.prophetNameEn.trim().lowercase()
                if (key.isNotBlank() && seenNames.add(key)) {
                    merged.add(s)
                }
            }
            merged
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            IslamicKnowledgeLibrary.getAllProphetStories()
        )

    // Hadith Explorer state (merges Admin-published Firestore Hadiths + curated library)
    private val _selectedHadithTopic = MutableStateFlow("ALL")
    val activeHadithTopic: StateFlow<String> = _selectedHadithTopic.asStateFlow()

    private val _fetchedHadiths = MutableStateFlow<List<DailyHadith>>(emptyList())

    val hadithList: StateFlow<List<DailyHadith>> = combine(
        firestoreHadiths,
        _fetchedHadiths,
        _selectedHadithTopic
    ) { remote, fetched, topic ->
        val matchingRemote = filterHadithsByTopic(remote, topic)
        val curated = if (topic == "ALL") {
            IslamicKnowledgeLibrary.getAllDailyHadiths()
        } else {
            IslamicKnowledgeLibrary.getHadiths(topic)
        }
        (matchingRemote + fetched + curated).distinctBy { h ->
            val textKey = h.textEn.ifBlank { h.textBn }.trim().take(70).lowercase()
            val arabicKey = h.arabicText.trim().take(40)
            val refKey = h.referenceSource.trim().lowercase()
            if (textKey.isNotBlank() || arabicKey.isNotBlank()) {
                "$textKey|$arabicKey|$refKey"
            } else {
                h.id
            }
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        IslamicKnowledgeLibrary.getAllDailyHadiths()
    )

    private val _isLoadingHadiths = MutableStateFlow(false)
    val isLoadingHadiths: StateFlow<Boolean> = _isLoadingHadiths.asStateFlow()

    private val _savedHadithIds = MutableStateFlow<Set<String>>(emptySet())
    val savedHadithIds: StateFlow<Set<String>> = _savedHadithIds.asStateFlow()

    // Stories of the Prophets (Nabi) state (preloaded with Admin/curated story)
    private val _prophetStory = MutableStateFlow(IslamicKnowledgeLibrary.findProphetStory("Prophet Adam (AS)"))
    val prophetStory: StateFlow<ProphetStory?> = _prophetStory.asStateFlow()

    private val _isLoadingStory = MutableStateFlow(false)
    val isLoadingStory: StateFlow<Boolean> = _isLoadingStory.asStateFlow()

    private val _isCurrentStorySaved = MutableStateFlow(false)
    val isCurrentStorySaved: StateFlow<Boolean> = _isCurrentStorySaved.asStateFlow()

    // AI Quiz generator state
    private val _isGeneratingQuiz = MutableStateFlow(false)
    val isGeneratingQuiz: StateFlow<Boolean> = _isGeneratingQuiz.asStateFlow()

    fun setMode(mode: AiMuftiMode) {
        _activeMode.value = mode
        _errorMessage.value = null
    }

    fun attachContext(context: AiMuftiContext) {
        _pendingContext.value = context
        _activeSessionId.value = null
        _localMessages.value = emptyList()
        _followUpSuggestions.value = emptyList()
        _activeMode.value = AiMuftiMode.ASK
        _errorMessage.value = null
    }

    fun clearContext() {
        _pendingContext.value = null
    }

    fun startNewSession() {
        _activeSessionId.value = null
        _localMessages.value = emptyList()
        _followUpSuggestions.value = emptyList()
        _pendingContext.value = null
        _errorMessage.value = null
    }

    fun selectSession(sessionId: String) {
        _activeSessionId.value = sessionId
        _localMessages.value = emptyList()
        _followUpSuggestions.value = emptyList()
        _pendingContext.value = null
        _activeMode.value = AiMuftiMode.ASK
        _errorMessage.value = null
    }

    fun deleteSession(sessionId: String) {
        if (sessionId.isBlank()) return
        viewModelScope.launch {
            val res = vaultRepository.deleteAiChatSession(currentUserId, sessionId)
            if (res.isSuccess && _activeSessionId.value == sessionId) {
                startNewSession()
            } else if (res.isFailure) {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to delete chat"
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun sendMessage(userText: String, language: AppLanguage) {
        val trimmed = userText.trim()
        if (trimmed.isBlank() || _isSending.value) return

        viewModelScope.launch {
            _isSending.value = true
            _errorMessage.value = null
            _followUpSuggestions.value = emptyList()

            val currentContext = _pendingContext.value
            val currentHistory = messagesState.value

            // Show the user's message immediately for crisp, responsive chat UX
            val localUserMsg = AiChatMessage(
                id = "local_user_${UUID.randomUUID()}",
                userId = currentUserId,
                sender = "user",
                text = trimmed
            )
            _localMessages.update { it + localUserMsg }

            var sessionId = _activeSessionId.value
            if (sessionId.isNullOrBlank()) {
                val created = vaultRepository.createAiChatSession(
                    uid = currentUserId,
                    title = trimmed.take(60),
                    language = language.code,
                    contextSummary = currentContext?.questionText.orEmpty()
                )
                sessionId = created.getOrNull()
                if (!sessionId.isNullOrBlank()) {
                    _activeSessionId.value = sessionId
                }
            }

            if (!sessionId.isNullOrBlank()) {
                vaultRepository.appendAiChatMessage(currentUserId, sessionId, "user", trimmed)
            }

            // Try live Gemini Mufti first if configured; seamlessly fall back to built-in Scholarly Engine on failure or offline
            val liveReply = if (aiMuftiService.isConfigured()) {
                aiMuftiService.generateReply(
                    history = currentHistory,
                    userMessage = trimmed,
                    language = language,
                    quizContext = currentContext
                ).getOrNull()
            } else {
                null
            }

            val finalReply: String
            val followUps: List<String>

            if (!liveReply.isNullOrBlank()) {
                finalReply = liveReply
                followUps = CuratedMuftiKnowledgeEngine.suggestFollowUps(trimmed, liveReply, language)
            } else {
                val fallback = CuratedMuftiKnowledgeEngine.generateAnswer(
                    userMessage = trimmed,
                    appLanguage = language,
                    quizContext = currentContext,
                    extraHadiths = firestoreHadiths.value,
                    extraStories = availableStories.value
                )
                finalReply = fallback.replyText
                followUps = fallback.followUpSuggestions
            }

            val localMuftiMsg = AiChatMessage(
                id = "local_mufti_${UUID.randomUUID()}",
                userId = currentUserId,
                sender = "mufti",
                text = finalReply
            )
            _localMessages.update { it + localMuftiMsg }
            _followUpSuggestions.value = followUps
            _pendingContext.value = null

            if (!sessionId.isNullOrBlank()) {
                val saved = vaultRepository.appendAiChatMessage(currentUserId, sessionId, "mufti", finalReply)
                if (saved.isSuccess) {
                    // Remote snapshot listener now holds the persisted messages; clear redundant local duplicates cleanly
                    _localMessages.value = emptyList()
                }
            }

            _isSending.value = false
        }
    }

    fun bookmarkMuftiReply(message: AiChatMessage, language: AppLanguage) {
        val key = message.id.ifBlank { message.text.hashCode().toString() }
        if (_savedMessageIds.value.contains(key)) return
        _savedMessageIds.update { it + key }
        viewModelScope.launch {
            val cleanSummary = message.text
                .replace("### ", "")
                .replace("## ", "")
                .replace("**", "")
                .trim()
            val titleSnippet = cleanSummary.lines()
                .firstOrNull { it.length > 10 && !it.startsWith("Bismillah", ignoreCase = true) && !it.startsWith("বিসমিল্লাহ") }
                ?.take(80)
                ?: if (language == AppLanguage.BANGLA) "মুফতির দিকনির্দেশনা" else "Mufti Scholarly Guidance"

            val item = BookmarkItem(
                userId = currentUserId,
                titleEn = titleSnippet,
                titleBn = titleSnippet,
                contentEn = cleanSummary.take(2500),
                contentBn = cleanSummary.take(2500),
                referenceSource = "AI Mufti Guidance",
                sourceType = "HADITH"
            )
            val res = vaultRepository.addBookmark(currentUserId, item)
            if (res.isFailure) {
                _savedMessageIds.update { it - key }
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save to Vault"
            }
        }
    }

    private fun filterHadithsByTopic(items: List<DailyHadith>, topic: String): List<DailyHadith> {
        val q = topic.trim().lowercase()
        if (q.isBlank() || q == "all") return items
        val tokens = q.split(" ", "&", "/").map { it.trim() }.filter { it.length >= 3 }
        return items.filter { h ->
            val haystack = "${h.topic} ${h.textEn} ${h.textBn} ${h.explanationEn} ${h.referenceSource}".lowercase()
            h.topic.equals(topic, ignoreCase = true) ||
                tokens.any { haystack.contains(it) }
        }
    }

    fun fetchHadiths(topic: String, append: Boolean = false) {
        val cleanTopic = topic.trim()
        if (cleanTopic.isBlank() || _isLoadingHadiths.value) return

        viewModelScope.launch {
            _isLoadingHadiths.value = true
            _errorMessage.value = null
            _selectedHadithTopic.value = cleanTopic
            if (!append) _fetchedHadiths.value = emptyList()

            val effectiveTopic = if (cleanTopic.equals("ALL", ignoreCase = true)) {
                "Essential Sahih Hadiths & Duas"
            } else {
                cleanTopic
            }
            val excludeRefs = if (append) hadithList.value.map { it.referenceSource } else emptyList()

            if (!aiMuftiService.isConfigured()) {
                _isLoadingHadiths.value = false
                return@launch
            }

            val res = aiMuftiService.generateHadithCollection(
                topic = effectiveTopic,
                count = 6,
                excludeRefs = excludeRefs
            )
            res.onSuccess { list ->
                if (append) {
                    _fetchedHadiths.update { existing -> (existing + list).distinctBy { it.id } }
                } else {
                    _fetchedHadiths.value = list
                }
            }.onFailure { err ->
                if (hadithList.value.isEmpty() || append) {
                    _errorMessage.value = err.localizedMessage ?: "Could not fetch additional Hadiths."
                }
            }
            _isLoadingHadiths.value = false
        }
    }

    fun bookmarkGeneratedHadith(hadith: DailyHadith) {
        if (_savedHadithIds.value.contains(hadith.id)) return
        _savedHadithIds.update { it + hadith.id }
        viewModelScope.launch {
            val item = BookmarkItem(
                userId = currentUserId,
                titleEn = "Sahih Hadith",
                titleBn = "সহীহ হাদীস",
                arabicText = hadith.arabicText,
                contentEn = buildString {
                    append(hadith.textEn)
                    if (hadith.explanationEn.isNotBlank()) {
                        append("\n\n").append(hadith.explanationEn)
                    }
                },
                contentBn = buildString {
                    append(hadith.textBn)
                    if (hadith.explanationBn.isNotBlank()) {
                        append("\n\n").append(hadith.explanationBn)
                    }
                },
                referenceSource = hadith.referenceSource,
                sourceType = hadith.type.ifBlank { "HADITH" }
            )
            val res = vaultRepository.addBookmark(currentUserId, item)
            if (res.isFailure) {
                _savedHadithIds.update { it - hadith.id }
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save bookmark"
            }
        }
    }

    fun fetchProphetStory(prophetName: String) {
        val cleanName = prophetName.trim()
        if (cleanName.isBlank() || _isLoadingStory.value) return

        viewModelScope.launch {
            _isLoadingStory.value = true
            _isCurrentStorySaved.value = false
            _errorMessage.value = null

            val lower = cleanName.lowercase()
            val localOrRemote = availableStories.value.firstOrNull { s ->
                s.prophetNameEn.lowercase() == lower ||
                    s.prophetNameBn.lowercase() == lower ||
                    s.prophetNameEn.lowercase().contains(lower) ||
                    s.titleEn.lowercase().contains(lower)
            } ?: IslamicKnowledgeLibrary.findProphetStory(cleanName)

            if (localOrRemote != null) {
                _prophetStory.value = localOrRemote
            }

            if (!aiMuftiService.isConfigured()) {
                if (localOrRemote == null) {
                    _errorMessage.value = "Story not found in the offline library. Choose any Prophet chip above."
                }
                _isLoadingStory.value = false
                return@launch
            }

            if (localOrRemote == null || !firestoreStories.value.any { it.prophetNameEn.equals(localOrRemote.prophetNameEn, ignoreCase = true) }) {
                val res = aiMuftiService.generateProphetStory(cleanName)
                res.onSuccess { story ->
                    _prophetStory.value = story
                }.onFailure { err ->
                    if (localOrRemote == null) {
                        _errorMessage.value = err.localizedMessage ?: "Could not load Prophet story."
                    }
                }
            }
            _isLoadingStory.value = false
        }
    }

    fun bookmarkProphetStory(story: ProphetStory) {
        if (_isCurrentStorySaved.value) return
        _isCurrentStorySaved.value = true
        viewModelScope.launch {
            val contentEn = buildString {
                append(story.summaryEn)
                if (story.keyLessonsEn.isNotEmpty()) {
                    append("\n\nKey Lessons:\n")
                    story.keyLessonsEn.forEach { append("- ").append(it).append('\n') }
                }
            }.trim()
            val contentBn = buildString {
                append(story.summaryBn)
                if (story.keyLessonsBn.isNotEmpty()) {
                    append("\n\nমূল শিক্ষা:\n")
                    story.keyLessonsBn.forEach { append("- ").append(it).append('\n') }
                }
            }.trim()

            val item = BookmarkItem(
                userId = currentUserId,
                titleEn = "${story.prophetNameEn}: ${story.titleEn}",
                titleBn = "${story.prophetNameBn}: ${story.titleBn}",
                contentEn = contentEn,
                contentBn = contentBn,
                referenceSource = story.primaryReference,
                sourceType = "STORY"
            )
            val res = vaultRepository.addBookmark(currentUserId, item)
            if (res.isFailure) {
                _isCurrentStorySaved.value = false
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save story"
            }
        }
    }

    fun generateAndStartQuiz(
        topic: String,
        questionCount: Int,
        onQuizReady: (Lesson, List<QuizQuestion>) -> Unit
    ) {
        val cleanTopic = topic.trim()
        if (cleanTopic.isBlank() || _isGeneratingQuiz.value) return

        viewModelScope.launch {
            _isGeneratingQuiz.value = true
            _errorMessage.value = null

            val fallbackQuestions = IslamicKnowledgeLibrary.getQuizQuestions(cleanTopic, questionCount)
            val res = if (aiMuftiService.isConfigured()) {
                aiMuftiService.generateQuizQuestions(
                    topic = cleanTopic,
                    count = questionCount
                )
            } else {
                Result.success(fallbackQuestions)
            }

            val finalQuestions = res.getOrElse { fallbackQuestions }
            if (finalQuestions.isNotEmpty()) {
                val virtualLesson = Lesson(
                    id = "ai_mufti_${System.currentTimeMillis()}",
                    categoryId = "ai_mufti",
                    titleEn = "Islamic Quiz: $cleanTopic",
                    titleBn = "ইসলামিক কুইজ: $cleanTopic",
                    descriptionEn = cleanTopic,
                    descriptionBn = cleanTopic,
                    levelNumber = 1L,
                    xpReward = (finalQuestions.size * 5L).coerceAtLeast(15L),
                    published = true
                )
                onQuizReady(virtualLesson, finalQuestions)
            } else {
                _errorMessage.value = "Could not load quiz questions."
            }
            _isGeneratingQuiz.value = false
        }
    }
}
