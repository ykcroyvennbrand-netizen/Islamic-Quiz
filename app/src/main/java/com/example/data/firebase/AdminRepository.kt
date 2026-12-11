package com.example.data.firebase

import com.example.data.model.DailyHadith
import com.example.data.model.Lesson
import com.example.data.model.NoticeItem
import com.example.data.model.ProphetStory
import com.example.data.model.QuizCategory
import com.example.data.model.QuizQuestion
import com.example.data.model.SUPER_ADMIN_UID
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireAdminUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Admin authentication required.")

    fun observeAllUsers(): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.xp }
            }
            .catch { error ->
                val root = unwrapFirestoreThrowable(error)
                if (auth.currentUser != null) handleFirestoreError(root, OperationType.LIST, "users")
                throw root
            }

    fun observeAllNotices(): Flow<List<NoticeItem>> =
        db.collection("notices")
            .snapshots()
            .map { snap ->
                snap.toObjects(NoticeItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val root = unwrapFirestoreThrowable(error)
                if (auth.currentUser != null) handleFirestoreError(root, OperationType.LIST, "notices")
                throw root
            }

    suspend fun saveCategory(category: QuizCategory): Result<String> {
        val isNew = category.id.isBlank()
        val docRef = if (isNew) db.collection("categories").document() else db.collection("categories").document(category.id)
        return try {
            requireAdminUid()
            val payload = mutableMapOf<String, Any>(
                "titleEn" to category.titleEn.trim(),
                "titleBn" to category.titleBn.trim(),
                "descriptionEn" to category.descriptionEn.trim(),
                "descriptionBn" to category.descriptionBn.trim(),
                "iconName" to category.iconName.ifBlank { "menu_book" },
                "iconUrl" to category.iconUrl.trim(),
                "orderIndex" to category.orderIndex,
                "active" to category.active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(categoryId: String): Result<Unit> {
        val path = "categories/$categoryId"
        return try {
            requireAdminUid()
            db.collection("categories").document(categoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveLesson(lesson: Lesson): Result<String> {
        val isNew = lesson.id.isBlank()
        val docRef = if (isNew) db.collection("lessons").document() else db.collection("lessons").document(lesson.id)
        return try {
            requireAdminUid()
            val payload = mutableMapOf<String, Any>(
                "categoryId" to lesson.categoryId,
                "titleEn" to lesson.titleEn.trim(),
                "titleBn" to lesson.titleBn.trim(),
                "descriptionEn" to lesson.descriptionEn.trim(),
                "descriptionBn" to lesson.descriptionBn.trim(),
                "levelNumber" to lesson.levelNumber,
                "xpReward" to lesson.xpReward,
                "orderIndex" to lesson.orderIndex,
                "published" to lesson.published,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
                if (lesson.published) {
                    postBroadcastNotification(
                        titleEn = "New Lesson: ${lesson.titleEn.trim()}",
                        titleBn = "নতুন পাঠ: ${lesson.titleBn.ifBlank { lesson.titleEn }.trim()}",
                        messageEn = "Level ${lesson.levelNumber} is now ready in your learning path!",
                        messageBn = "ধাপ ${lesson.levelNumber} এখন আপনার শেখার পথে যুক্ত হয়েছে!",
                        type = "NEW_LESSON"
                    )
                }
            } else {
                docRef.update(payload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteLesson(lessonId: String): Result<Unit> {
        val path = "lessons/$lessonId"
        return try {
            requireAdminUid()
            db.collection("lessons").document(lessonId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveQuestion(question: QuizQuestion): Result<Unit> {
        val isNew = question.id.isBlank()
        val docRef = if (isNew) db.collection("questions").document() else db.collection("questions").document(question.id)
        return try {
            requireAdminUid()
            val payload = mutableMapOf<String, Any>(
                "lessonId" to question.lessonId,
                "categoryId" to question.categoryId,
                "type" to question.type,
                "questionEn" to question.questionEn.trim(),
                "questionBn" to question.questionBn.trim(),
                "arabicText" to question.arabicText.trim(),
                "optionsEn" to question.optionsEn,
                "optionsBn" to question.optionsBn,
                "correctIndex" to question.correctIndex,
                "correctAnswerEn" to question.correctAnswerEn.trim(),
                "correctAnswerBn" to question.correctAnswerBn.trim(),
                "explanationEn" to question.explanationEn.trim(),
                "explanationBn" to question.explanationBn.trim(),
                "referenceSource" to question.referenceSource.trim(),
                "referenceTextEn" to question.referenceTextEn.trim(),
                "referenceTextBn" to question.referenceTextBn.trim(),
                "orderIndex" to question.orderIndex,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteQuestion(questionId: String): Result<Unit> {
        val path = "questions/$questionId"
        return try {
            requireAdminUid()
            db.collection("questions").document(questionId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveDailyHadith(hadith: DailyHadith): Result<Unit> {
        val isNew = hadith.id.isBlank()
        val docRef = if (isNew) db.collection("dailyHadiths").document() else db.collection("dailyHadiths").document(hadith.id)
        return try {
            requireAdminUid()
            val payload = mutableMapOf<String, Any>(
                "type" to hadith.type,
                "topic" to hadith.topic.trim(),
                "arabicText" to hadith.arabicText.trim(),
                "textEn" to hadith.textEn.trim(),
                "textBn" to hadith.textBn.trim(),
                "explanationEn" to hadith.explanationEn.trim(),
                "explanationBn" to hadith.explanationBn.trim(),
                "referenceSource" to hadith.referenceSource.trim(),
                "active" to hadith.active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteDailyHadith(hadithId: String): Result<Unit> {
        val path = "dailyHadiths/$hadithId"
        return try {
            requireAdminUid()
            db.collection("dailyHadiths").document(hadithId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveProphetStory(story: ProphetStory): Result<String> {
        val isNew = story.id.isBlank()
        val docRef = if (isNew) db.collection("prophetStories").document() else db.collection("prophetStories").document(story.id)
        return try {
            requireAdminUid()
            val safeNameEn = story.prophetNameEn.ifBlank { story.prophetNameBn }.trim()
            val safeTitleEn = story.titleEn.ifBlank { story.titleBn.ifBlank { safeNameEn } }.trim()
            val chaptersPayload = story.chapters.map { ch ->
                mapOf(
                    "headingEn" to ch.headingEn.trim(),
                    "headingBn" to ch.headingBn.trim(),
                    "storyEn" to ch.storyEn.trim(),
                    "storyBn" to ch.storyBn.trim(),
                    "quranRef" to ch.quranRef.trim()
                )
            }
            val payload = mutableMapOf<String, Any>(
                "prophetNameEn" to safeNameEn,
                "prophetNameBn" to story.prophetNameBn.trim(),
                "titleEn" to safeTitleEn,
                "titleBn" to story.titleBn.trim(),
                "summaryEn" to story.summaryEn.trim(),
                "summaryBn" to story.summaryBn.trim(),
                "primaryReference" to story.primaryReference.trim(),
                "chapters" to chaptersPayload,
                "keyLessonsEn" to story.keyLessonsEn.map { it.trim() }.filter { it.isNotBlank() },
                "keyLessonsBn" to story.keyLessonsBn.map { it.trim() }.filter { it.isNotBlank() },
                "orderIndex" to story.orderIndex,
                "active" to story.active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
                if (story.active) {
                    postBroadcastNotification(
                        titleEn = "New Story: $safeNameEn",
                        titleBn = "নতুন কাহিনী: ${story.prophetNameBn.ifBlank { safeNameEn }.trim()}",
                        messageEn = safeTitleEn,
                        messageBn = story.titleBn.ifBlank { safeTitleEn }.trim(),
                        type = "ANNOUNCEMENT"
                    )
                }
            } else {
                docRef.update(payload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteProphetStory(storyId: String): Result<Unit> {
        val path = "prophetStories/$storyId"
        return try {
            requireAdminUid()
            db.collection("prophetStories").document(storyId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveNotice(notice: NoticeItem): Result<Unit> {
        val isNew = notice.id.isBlank()
        val docRef = if (isNew) db.collection("notices").document() else db.collection("notices").document(notice.id)
        return try {
            val adminUid = requireAdminUid()
            val payload = mutableMapOf<String, Any>(
                "titleEn" to notice.titleEn.trim(),
                "titleBn" to notice.titleBn.trim(),
                "bodyEn" to notice.bodyEn.trim(),
                "bodyBn" to notice.bodyBn.trim(),
                "type" to notice.type,
                "targetCategoryId" to notice.targetCategoryId,
                "active" to notice.active,
                "createdBy" to (notice.createdBy.ifBlank { adminUid }),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
                if (notice.active) {
                    val notifType = if (notice.type == "CHALLENGE") "CHALLENGE" else "ANNOUNCEMENT"
                    postBroadcastNotification(
                        titleEn = notice.titleEn.trim(),
                        titleBn = notice.titleBn.ifBlank { notice.titleEn }.trim(),
                        messageEn = notice.bodyEn.trim(),
                        messageBn = notice.bodyBn.ifBlank { notice.bodyEn }.trim(),
                        type = notifType
                    )
                }
            } else {
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotice(noticeId: String): Result<Unit> {
        val path = "notices/$noticeId"
        return try {
            requireAdminUid()
            db.collection("notices").document(noticeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAdminRole(
        targetUid: String,
        grantAdmin: Boolean,
        permissions: List<String>
    ): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            val callerUid = requireAdminUid()
            check(callerUid == SUPER_ADMIN_UID) { "Only the Super Admin can manage Admin roles." }
            require(targetUid != SUPER_ADMIN_UID) { "Super Admin role cannot be modified." }
            val newRole = if (grantAdmin) UserRole.ADMIN.key else UserRole.USER.key
            val newPerms = if (grantAdmin) permissions.distinct() else emptyList()
            db.collection("users").document(targetUid)
                .update(
                    mapOf(
                        "role" to newRole,
                        "permissions" to newPerms,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun postBroadcastNotification(
        titleEn: String,
        titleBn: String,
        messageEn: String,
        messageBn: String,
        type: String
    ) {
        val docRef = db.collection("notifications").document()
        docRef.set(
            mapOf(
                "userId" to "all",
                "titleEn" to titleEn,
                "titleBn" to titleBn,
                "messageEn" to messageEn,
                "messageBn" to messageBn,
                "type" to type,
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }
}
