package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.LearningRepository
import com.example.data.firebase.UserRepository
import com.example.data.firebase.VaultAndNoticeRepository
import com.example.data.firebase.unwrapFirestoreThrowable
import com.example.data.model.BookmarkItem
import com.example.data.model.DailyHadith
import com.example.data.model.LeaderboardEntry
import com.example.data.model.Lesson
import com.example.data.model.MAX_HEARTS
import com.example.data.model.NoticeItem
import com.example.data.model.NotificationItem
import com.example.data.model.QuizCategory
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.remote.ImageUploadService
import com.example.localization.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val currentUserId: String,
    private val userRepository: UserRepository,
    private val learningRepository: LearningRepository,
    private val vaultRepository: VaultAndNoticeRepository,
    private val imageUploadService: ImageUploadService
) : ViewModel() {

    private companion object {
        const val TAG = "MainViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }

    val userProfileState: StateFlow<UiState<UserProfile?>> = userRepository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreThrowable(error)
            Log.w(TAG, "Profile error", root)
            emit(UiState.Error(root.localizedMessage ?: "Failed to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val categoriesState: StateFlow<UiState<List<QuizCategory>>> = learningRepository.observeCategories()
        .map<List<QuizCategory>, UiState<List<QuizCategory>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreThrowable(error)
            emit(UiState.Error(root.localizedMessage ?: "Failed to load categories"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val lessonsState: StateFlow<UiState<List<Lesson>>> = learningRepository.observeLessons()
        .map<List<Lesson>, UiState<List<Lesson>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreThrowable(error)
            emit(UiState.Error(root.localizedMessage ?: "Failed to load lessons"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val dailyHadithsState: StateFlow<UiState<List<DailyHadith>>> = learningRepository.observeDailyHadiths()
        .map<List<DailyHadith>, UiState<List<DailyHadith>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreThrowable(error)
            emit(UiState.Error(root.localizedMessage ?: "Failed to load daily hadiths"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val bookmarksState: StateFlow<UiState<List<BookmarkItem>>> = vaultRepository.observeBookmarks(currentUserId)
        .map<List<BookmarkItem>, UiState<List<BookmarkItem>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreThrowable(error)
            emit(UiState.Error(root.localizedMessage ?: "Failed to load bookmarks"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val noticesState: StateFlow<UiState<List<NoticeItem>>> = vaultRepository.observeActiveNotices()
        .map<List<NoticeItem>, UiState<List<NoticeItem>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreThrowable(error)
            emit(UiState.Error(root.localizedMessage ?: "Failed to load notices"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val notificationsState: StateFlow<UiState<List<NotificationItem>>> = vaultRepository.observeNotifications(currentUserId)
        .map<List<NotificationItem>, UiState<List<NotificationItem>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreThrowable(error)
            emit(UiState.Error(root.localizedMessage ?: "Failed to load notifications"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> = userRepository.observeLeaderboard()
        .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreThrowable(error)
            emit(UiState.Error(root.localizedMessage ?: "Failed to load leaderboard"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isUploadingPhoto = MutableStateFlow(false)
    val isUploadingPhoto: StateFlow<Boolean> = _isUploadingPhoto.asStateFlow()

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun isImageHostingConfigured(): Boolean = imageUploadService.isUploadConfigured()

    fun syncLanguageToFirestore(language: AppLanguage) {
        viewModelScope.launch {
            userRepository.updatePreferredLanguage(currentUserId, language.code)
        }
    }

    fun bookmarkDailyHadith(hadith: DailyHadith) {
        viewModelScope.launch {
            val item = BookmarkItem(
                userId = currentUserId,
                titleEn = when (hadith.type) {
                    "AYAH" -> "Daily Quranic Ayah"
                    "DUA" -> "Daily Dua"
                    else -> "Daily Hadith"
                },
                titleBn = when (hadith.type) {
                    "AYAH" -> "দৈনিক কুরআনের আয়াত"
                    "DUA" -> "দৈনিক দোয়া"
                    else -> "দৈনিক হাদীস"
                },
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
                sourceType = hadith.type
            )
            val res = vaultRepository.addBookmark(currentUserId, item)
            if (res.isFailure) {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save bookmark"
            }
        }
    }

    fun updateBookmarkNote(bookmarkId: String, note: String) {
        viewModelScope.launch {
            val res = vaultRepository.updateBookmarkNote(currentUserId, bookmarkId, note)
            if (res.isFailure) {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update note"
            }
        }
    }

    fun deleteBookmark(bookmarkId: String) {
        viewModelScope.launch {
            val res = vaultRepository.deleteBookmark(currentUserId, bookmarkId)
            if (res.isFailure) {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to delete bookmark"
            }
        }
    }

    fun markNotificationRead(item: NotificationItem) {
        viewModelScope.launch {
            vaultRepository.markNotificationRead(currentUserId, item)
        }
    }

    fun markAllNotificationsRead() {
        val current = (notificationsState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            vaultRepository.markAllNotificationsRead(currentUserId, current)
        }
    }

    fun updateUserName(newName: String) {
        viewModelScope.launch {
            val res = userRepository.updateUserName(currentUserId, newName)
            if (res.isFailure) {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update name"
            }
        }
    }

    fun uploadAndSetProfilePhoto(context: Context, uri: Uri) {
        viewModelScope.launch {
            _isUploadingPhoto.value = true
            val uploadRes = imageUploadService.uploadImage(context, uri)
            uploadRes.onSuccess { httpsUrl ->
                val saveRes = userRepository.updateProfilePhoto(currentUserId, httpsUrl)
                if (saveRes.isFailure) {
                    _actionMessage.value = saveRes.exceptionOrNull()?.localizedMessage ?: "Failed to save photo URL"
                }
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Photo upload failed"
            }
            _isUploadingPhoto.value = false
        }
    }

    fun setDirectProfilePhotoUrl(url: String) {
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://")) {
            _actionMessage.value = "Please provide a valid https:// image URL"
            return
        }
        viewModelScope.launch {
            val res = userRepository.updateProfilePhoto(currentUserId, trimmed)
            if (res.isFailure) {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save URL"
            }
        }
    }

    fun restoreFullHearts() {
        viewModelScope.launch {
            userRepository.updateHearts(currentUserId, MAX_HEARTS)
        }
    }
}
