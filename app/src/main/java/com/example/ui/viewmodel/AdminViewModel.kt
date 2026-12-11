package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.content.IslamicKnowledgeLibrary
import com.example.data.firebase.AdminRepository
import com.example.data.firebase.LearningRepository
import com.example.data.firebase.unwrapFirestoreThrowable
import com.example.data.model.AdminDashboardStats
import com.example.data.model.DailyHadith
import com.example.data.model.Lesson
import com.example.data.model.NoticeItem
import com.example.data.model.ProphetStory
import com.example.data.model.QuizCategory
import com.example.data.model.QuizQuestion
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.remote.AiMuftiService
import com.example.data.remote.ImageUploadService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdminViewModel(
    private val adminRepository: AdminRepository,
    learningRepository: LearningRepository,
    private val imageUploadService: ImageUploadService,
    private val aiMuftiService: AiMuftiService
) : ViewModel() {

    val users: StateFlow<List<UserProfile>> = adminRepository.observeAllUsers()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val categories: StateFlow<List<QuizCategory>> = learningRepository.observeCategories(includeInactive = true)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val lessons: StateFlow<List<Lesson>> = learningRepository.observeLessons(includeUnpublished = true)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val questions: StateFlow<List<QuizQuestion>> = learningRepository.observeAllQuestions()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val dailyHadiths: StateFlow<List<DailyHadith>> = learningRepository.observeDailyHadiths(includeInactive = true)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notices: StateFlow<List<NoticeItem>> = adminRepository.observeAllNotices()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val prophetStories: StateFlow<List<ProphetStory>> = learningRepository.observeProphetStories(includeInactive = true)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val stats: StateFlow<AdminDashboardStats> = combine(
        users,
        categories,
        lessons,
        questions,
        dailyHadiths,
        prophetStories,
        notices
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val uList = arr[0] as List<UserProfile>
        @Suppress("UNCHECKED_CAST")
        val cList = arr[1] as List<QuizCategory>
        @Suppress("UNCHECKED_CAST")
        val lList = arr[2] as List<Lesson>
        @Suppress("UNCHECKED_CAST")
        val qList = arr[3] as List<QuizQuestion>
        @Suppress("UNCHECKED_CAST")
        val hList = arr[4] as List<DailyHadith>
        @Suppress("UNCHECKED_CAST")
        val sList = arr[5] as List<ProphetStory>
        @Suppress("UNCHECKED_CAST")
        val nList = arr[6] as List<NoticeItem>

        AdminDashboardStats(
            totalUsers = uList.count { it.resolvedRole != UserRole.GUEST },
            guestLearners = uList.count { it.resolvedRole == UserRole.GUEST },
            totalCategories = cList.size,
            totalLessons = lList.size,
            totalQuestions = qList.size,
            totalHadiths = hList.size,
            totalStories = sList.size,
            activeNotices = nList.count { it.active }
        )
    }.catch { error ->
        unwrapFirestoreThrowable(error)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AdminDashboardStats())

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    fun clearStatus() {
        _statusMessage.value = null
        _successMessage.value = null
    }

    fun isImageHostingConfigured(): Boolean = imageUploadService.isUploadConfigured()

    fun uploadCategoryIcon(context: Context, uri: Uri, onUrlReady: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = imageUploadService.uploadImage(context, uri)
            res.onSuccess { url ->
                onUrlReady(url)
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Icon upload failed"
            }
            _isBusy.value = false
        }
    }

    fun saveCategory(category: QuizCategory, onDone: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepository.saveCategory(category)
            _isBusy.value = false
            if (res.isSuccess) {
                onDone()
            } else {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save category"
            }
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            val res = adminRepository.deleteCategory(categoryId)
            if (res.isFailure) {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Delete failed"
            }
        }
    }

    fun saveLesson(lesson: Lesson, onDone: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepository.saveLesson(lesson)
            _isBusy.value = false
            if (res.isSuccess) onDone()
            else _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save lesson"
        }
    }

    fun deleteLesson(lessonId: String) {
        viewModelScope.launch {
            val res = adminRepository.deleteLesson(lessonId)
            if (res.isFailure) _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Delete failed"
        }
    }

    fun saveQuestion(question: QuizQuestion, onDone: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepository.saveQuestion(question)
            _isBusy.value = false
            if (res.isSuccess) onDone()
            else _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save question"
        }
    }

    fun deleteQuestion(questionId: String) {
        viewModelScope.launch {
            val res = adminRepository.deleteQuestion(questionId)
            if (res.isFailure) _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Delete failed"
        }
    }

    fun saveDailyHadith(hadith: DailyHadith, onDone: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepository.saveDailyHadith(hadith)
            _isBusy.value = false
            if (res.isSuccess) onDone()
            else _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save daily hadith"
        }
    }

    fun deleteDailyHadith(hadithId: String) {
        viewModelScope.launch {
            val res = adminRepository.deleteDailyHadith(hadithId)
            if (res.isFailure) _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Delete failed"
        }
    }

    fun saveProphetStory(story: ProphetStory, onDone: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepository.saveProphetStory(story)
            _isBusy.value = false
            if (res.isSuccess) {
                _successMessage.value = "Story published!"
                onDone()
            } else {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save story"
            }
        }
    }

    fun deleteProphetStory(storyId: String) {
        viewModelScope.launch {
            val res = adminRepository.deleteProphetStory(storyId)
            if (res.isFailure) _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Delete failed"
        }
    }

    fun saveNotice(notice: NoticeItem, onDone: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepository.saveNotice(notice)
            _isBusy.value = false
            if (res.isSuccess) onDone()
            else _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save notice"
        }
    }

    fun deleteNotice(noticeId: String) {
        viewModelScope.launch {
            val res = adminRepository.deleteNotice(noticeId)
            if (res.isFailure) _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Delete failed"
        }
    }

    fun updateAdminRole(targetUid: String, grantAdmin: Boolean, permissions: List<String>, onDone: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepository.updateAdminRole(targetUid, grantAdmin, permissions)
            _isBusy.value = false
            if (res.isSuccess) onDone()
            else _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update role"
        }
    }

    fun publishStarterIslamicLibrary(successLabel: String) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            _statusMessage.value = null
            _successMessage.value = null

            val existingCatTitles = categories.value.map { it.titleEn.trim().lowercase() }.toSet()
            val existingHadithRefs = dailyHadiths.value.map { it.referenceSource.trim().lowercase() }.toSet()
            val existingStoryNames = prophetStories.value.map { it.prophetNameEn.trim().lowercase() }.toSet()

            var publishedCats = 0
            var publishedQuestions = 0
            var publishedHadiths = 0
            var publishedStories = 0

            IslamicKnowledgeLibrary.getCuratedBundles().forEach { bundle ->
                val catTitleKey = bundle.category.titleEn.trim().lowercase()
                if (!existingCatTitles.contains(catTitleKey)) {
                    val catId = adminRepository.saveCategory(
                        bundle.category.copy(id = "", active = true)
                    ).getOrNull()
                    if (!catId.isNullOrBlank()) {
                        publishedCats++
                        val lessonId = adminRepository.saveLesson(
                            bundle.lesson.copy(id = "", categoryId = catId, published = true)
                        ).getOrNull()
                        if (!lessonId.isNullOrBlank()) {
                            bundle.questions.forEach { q ->
                                val qRes = adminRepository.saveQuestion(
                                    q.copy(id = "", categoryId = catId, lessonId = lessonId)
                                )
                                if (qRes.isSuccess) publishedQuestions++
                            }
                        }
                    }
                }
            }

            IslamicKnowledgeLibrary.getAllDailyHadiths().forEach { hadith ->
                if (!existingHadithRefs.contains(hadith.referenceSource.trim().lowercase())) {
                    val hRes = adminRepository.saveDailyHadith(hadith.copy(id = "", active = true))
                    if (hRes.isSuccess) publishedHadiths++
                }
            }

            IslamicKnowledgeLibrary.getAllProphetStories().forEachIndexed { idx, story ->
                if (!existingStoryNames.contains(story.prophetNameEn.trim().lowercase())) {
                    val sRes = adminRepository.saveProphetStory(
                        story.copy(id = "", orderIndex = idx.toLong(), active = true)
                    )
                    if (sRes.isSuccess) publishedStories++
                }
            }

            _isBusy.value = false
            if (publishedCats > 0 || publishedQuestions > 0 || publishedHadiths > 0 || publishedStories > 0) {
                _successMessage.value = "$successLabel ($publishedCats categories, $publishedQuestions questions, $publishedHadiths Hadiths, $publishedStories stories)"
            } else {
                _successMessage.value = successLabel
            }
        }
    }

    fun generateAndPublishHadiths(topic: String, count: Int, onDone: (Int) -> Unit) {
        val clean = topic.trim()
        if (clean.isBlank() || _isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            _statusMessage.value = null
            val curated = IslamicKnowledgeLibrary.getHadiths(clean).take(count.coerceIn(1, 10))
            val gen = if (aiMuftiService.isConfigured()) {
                aiMuftiService.generateHadithCollection(topic = clean, count = count)
            } else {
                Result.success(curated)
            }
            val list = gen.getOrElse { curated }
            if (list.isNotEmpty()) {
                var savedCount = 0
                list.forEach { hadith ->
                    val saveRes = adminRepository.saveDailyHadith(
                        hadith.copy(id = "", topic = hadith.topic.ifBlank { clean }, active = true)
                    )
                    if (saveRes.isSuccess) savedCount++
                }
                _isBusy.value = false
                if (savedCount > 0) {
                    _successMessage.value = "Published $savedCount Hadiths to Firestore!"
                    onDone(savedCount)
                } else _statusMessage.value = "Failed to save Hadiths to Firestore."
            } else {
                _isBusy.value = false
                _statusMessage.value = gen.exceptionOrNull()?.localizedMessage ?: "Generation failed"
            }
        }
    }

    fun generateAndPublishProphetStory(prophetName: String, onDone: () -> Unit) {
        val clean = prophetName.trim()
        if (clean.isBlank() || _isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            _statusMessage.value = null
            val curated = IslamicKnowledgeLibrary.findProphetStory(clean)
            val gen = if (aiMuftiService.isConfigured()) {
                aiMuftiService.generateProphetStory(clean)
            } else {
                curated?.let { Result.success(it) } ?: Result.failure(IllegalStateException("Gemini key not configured and no built-in story matched '$clean'."))
            }
            val story = gen.getOrElse { err ->
                if (curated != null) curated
                else {
                    _isBusy.value = false
                    _statusMessage.value = err.localizedMessage ?: "Story generation failed"
                    return@launch
                }
            }
            val saveRes = adminRepository.saveProphetStory(
                story.copy(id = "", orderIndex = prophetStories.value.size.toLong(), active = true)
            )
            _isBusy.value = false
            if (saveRes.isSuccess) {
                _successMessage.value = "Published story of ${story.prophetNameEn}!"
                onDone()
            } else {
                _statusMessage.value = saveRes.exceptionOrNull()?.localizedMessage ?: "Failed to save story"
            }
        }
    }

    fun generateAndPublishLessonWithQuiz(
        topic: String,
        titleBn: String,
        iconKey: String,
        questionCount: Int,
        onDone: (Int) -> Unit
    ) {
        val clean = topic.trim()
        if (clean.isBlank() || _isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            _statusMessage.value = null

            val existingCategory = categories.value.firstOrNull {
                it.titleEn.equals(clean, ignoreCase = true)
            }
            val categoryId = existingCategory?.id ?: adminRepository.saveCategory(
                QuizCategory(
                    titleEn = clean,
                    titleBn = titleBn.ifBlank { clean },
                    descriptionEn = "Authentic lessons & quiz on $clean",
                    descriptionBn = "${titleBn.ifBlank { clean }} বিষয়ক প্রামাণিক পাঠ ও কুইজ",
                    iconName = iconKey.ifBlank { "menu_book" },
                    orderIndex = categories.value.size.toLong(),
                    active = true
                )
            ).getOrElse { err ->
                _isBusy.value = false
                _statusMessage.value = err.localizedMessage ?: "Failed to create category"
                return@launch
            }

            val existingInCat = lessons.value.count { it.categoryId == categoryId }
            val lessonId = adminRepository.saveLesson(
                Lesson(
                    categoryId = categoryId,
                    titleEn = "$clean — Level ${existingInCat + 1}",
                    titleBn = "${titleBn.ifBlank { clean }} — ধাপ ${existingInCat + 1}",
                    descriptionEn = "Quiz guided by authentic Quran & Sunnah references",
                    descriptionBn = "কুরআন ও সুন্নাহর প্রামাণিক সূত্রভিত্তিক কুইজ",
                    levelNumber = (existingInCat + 1).toLong(),
                    xpReward = (questionCount * 5L).coerceAtLeast(20L),
                    orderIndex = existingInCat.toLong(),
                    published = true
                )
            ).getOrElse { err ->
                _isBusy.value = false
                _statusMessage.value = err.localizedMessage ?: "Failed to create lesson"
                return@launch
            }

            val fallback = IslamicKnowledgeLibrary.getQuizQuestions(clean, questionCount)
            val qRes = if (aiMuftiService.isConfigured()) {
                aiMuftiService.generateQuizQuestions(
                    topic = clean,
                    count = questionCount,
                    categoryId = categoryId,
                    lessonId = lessonId
                )
            } else {
                Result.success(fallback)
            }
            val list = qRes.getOrElse { fallback }
            if (list.isNotEmpty()) {
                var savedCount = 0
                list.forEach { q ->
                    val res = adminRepository.saveQuestion(q.copy(id = "", lessonId = lessonId, categoryId = categoryId))
                    if (res.isSuccess) savedCount++
                }
                _isBusy.value = false
                if (savedCount > 0) onDone(savedCount)
                else _statusMessage.value = "Lesson created, but saving questions failed."
            } else {
                _isBusy.value = false
                _statusMessage.value = qRes.exceptionOrNull()?.localizedMessage ?: "Quiz generation failed"
            }
        }
    }
}
