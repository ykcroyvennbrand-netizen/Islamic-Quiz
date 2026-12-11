package com.example.data.content

import com.example.data.model.DailyHadith
import com.example.data.model.Lesson
import com.example.data.model.ProphetStory
import com.example.data.model.QuizCategory
import com.example.data.model.QuizQuestion
import java.util.Calendar

object IslamicKnowledgeLibrary {

    fun getDailyReflection(): DailyHadith {
        val all = CuratedHadithLibrary.allDailyHadiths()
        val dayIndex = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        return all[dayIndex % all.size]
    }

    fun getHadiths(topic: String, excludeRefs: List<String> = emptyList()): List<DailyHadith> =
        CuratedHadithLibrary.getHadiths(topic, excludeRefs)

    fun getAllDailyHadiths(): List<DailyHadith> = CuratedHadithLibrary.allDailyHadiths()

    fun getAllProphetStories(): List<ProphetStory> = CuratedProphetStoriesPart2.all

    fun findProphetStory(query: String): ProphetStory? {
        val q = query.trim().lowercase()
        if (q.isBlank()) return CuratedProphetStoriesPart2.muhammad
        return CuratedProphetStoriesPart2.all.firstOrNull { story ->
            val en = story.prophetNameEn.lowercase()
            val bn = story.prophetNameBn.lowercase()
            val title = story.titleEn.lowercase()
            en.contains(q) || q.contains(en.removePrefix("prophet ").substringBefore(" (")) ||
                bn.contains(q) || title.contains(q)
        }
    }

    fun getCuratedCategories(): List<QuizCategory> =
        CuratedQuizLibrary.bundles.map { it.category }

    fun getCuratedLessons(): List<Lesson> =
        CuratedQuizLibrary.bundles.map { it.lesson }

    fun getCuratedBundles(): List<CuratedCurriculumBundle> = CuratedQuizLibrary.bundles

    fun getQuestionsForLesson(lessonId: String): List<QuizQuestion> =
        CuratedQuizLibrary.bundles.firstOrNull { it.lesson.id == lessonId }?.questions.orEmpty()

    fun getQuizQuestions(topic: String, count: Int = 6): List<QuizQuestion> =
        CuratedQuizLibrary.getQuestionsForTopic(topic, count)
}
