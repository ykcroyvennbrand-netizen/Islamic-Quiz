package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AiMuftiContext
import com.example.data.model.DailyHadith
import com.example.data.model.ProphetStory
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.TactileOutlinedButton
import com.example.ui.components.TactilePrimaryButton
import com.example.ui.components.TactileSurfaceCard
import com.example.ui.theme.ArabicFontFamily
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.MintBorder
import com.example.ui.theme.MintTintSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftSurface
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HadithLibraryStudioView(
    hadiths: List<DailyHadith>,
    activeTopic: String,
    isLoading: Boolean,
    savedIds: Set<String>,
    language: AppLanguage,
    onLoadTopic: (String, Boolean) -> Unit,
    onBookmark: (DailyHadith) -> Unit,
    onAskMufti: (AiMuftiContext) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val presetTopics = if (language == AppLanguage.BANGLA) {
        listOf(
            strings.allHadithsTopicLabel to "ALL",
            "ঈমান ও তাওহীদ" to "Iman & Faith",
            "নামাজ ও পবিত্রতা" to "Salah & Prayer",
            "উত্তম চরিত্র (আখলাক)" to "Good Character & Akhlaq",
            "পিতামাতার প্রতি সদ্ব্যবহার" to "Respecting Parents & Family",
            "দান ও সাদাকাহ" to "Charity & Zakat",
            "দোয়া ও জিকির" to "Dua & Dhikr",
            "সবর ও কৃতজ্ঞতা" to "Patience & Gratitude",
            "ইলম অর্জন" to "Virtues of Seeking Knowledge"
        )
    } else {
        listOf(
            strings.allHadithsTopicLabel to "ALL",
            "Iman & Faith" to "Iman & Faith",
            "Salah & Prayer" to "Salah & Prayer",
            "Good Character" to "Good Character & Akhlaq",
            "Parents & Family" to "Respecting Parents & Family",
            "Charity & Zakat" to "Charity & Zakat",
            "Dua & Dhikr" to "Dua & Dhikr",
            "Patience & Shukr" to "Patience & Gratitude",
            "Seeking Knowledge" to "Virtues of Seeking Knowledge"
        )
    }

    var customTopic by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "hadith_topic_picker") {
            TactileSurfaceCard(
                containerColor = SoftSurface,
                borderColor = SubtleBorder
            ) {
                Text(
                    text = strings.aiHadithTopicLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(presetTopics) { (label, query) ->
                        FilterChip(
                            selected = activeTopic.equals(query, ignoreCase = true),
                            onClick = { onLoadTopic(query, false) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MintTintSurface,
                                selectedLabelColor = EmeraldDark
                            )
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = customTopic,
                    onValueChange = { customTopic = it },
                    placeholder = { Text(strings.aiCustomTopicPlaceholder) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_hadith_topic_input")
                )
                Spacer(Modifier.height(10.dp))
                TactilePrimaryButton(
                    text = if (isLoading) strings.aiGeneratingKnowledge else strings.aiGetHadithsButton,
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "ai_get_hadiths_button",
                    onClick = {
                        val topicToFetch = customTopic.trim().ifBlank {
                            activeTopic.ifBlank { presetTopics.first().second }
                        }
                        onLoadTopic(topicToFetch, false)
                    }
                )
            }
        }

        if (isLoading && hadiths.isEmpty()) {
            item(key = "hadith_loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = EmeraldPrimary)
                        Spacer(Modifier.height(10.dp))
                        Text(strings.aiGeneratingKnowledge, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        } else if (hadiths.isEmpty()) {
            item(key = "hadith_empty") {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    title = strings.aiModeHadiths,
                    body = strings.aiHadithsEmptyHint
                )
            }
        } else {
            itemsIndexed(hadiths, key = { idx, h -> "${h.id.ifBlank { "hadith" }}_$idx" }) { _, hadith ->
                val isSaved = savedIds.contains(hadith.id)
                TactileSurfaceCard(
                    containerColor = SoftSurface,
                    borderColor = MintBorder,
                    cornerRadius = 20.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(shape = RoundedCornerShape(8.dp), color = EmeraldSoft) {
                            Text(
                                text = when (hadith.type) {
                                    "AYAH" -> strings.dailyAyahBadge
                                    "DUA" -> strings.duaBadge
                                    else -> strings.dailyHadithBadge
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldDark,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        if (hadith.referenceSource.isNotBlank()) {
                            Text(
                                text = hadith.referenceSource,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = GoldAccent
                            )
                        }
                    }

                    if (hadith.arabicText.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = hadith.arabicText,
                            fontFamily = ArabicFontFamily,
                            fontSize = 21.sp,
                            lineHeight = 34.sp,
                            color = TextPrimary,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = hadith.localizedText(language),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary
                    )

                    val explanation = hadith.localizedExplanation(language)
                    if (explanation.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PureWhite,
                            border = BorderStroke(1.dp, SubtleBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TactileOutlinedButton(
                            text = if (isSaved) strings.savedInVault else strings.saveToVault,
                            icon = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            borderColor = if (isSaved) EmeraldPrimary else SubtleBorder,
                            contentColor = if (isSaved) EmeraldPrimary else TextPrimary,
                            onClick = { onBookmark(hadith) },
                            modifier = Modifier.weight(1f)
                        )
                        TactileOutlinedButton(
                            text = strings.askAiMufti,
                            icon = Icons.Rounded.AutoAwesome,
                            borderColor = GoldAccent,
                            contentColor = GoldAccent,
                            onClick = {
                                onAskMufti(
                                    AiMuftiContext(
                                        questionText = hadith.localizedText(language),
                                        arabicText = hadith.arabicText,
                                        explanation = explanation,
                                        referenceSource = hadith.referenceSource
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item(key = "hadith_load_more") {
                TactileOutlinedButton(
                    text = if (isLoading) strings.aiGeneratingKnowledge else strings.aiLoadMoreHadiths,
                    icon = Icons.Rounded.Refresh,
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "ai_load_more_hadiths_button",
                    onClick = {
                        onLoadTopic(activeTopic.ifBlank { presetTopics.first().second }, true)
                    }
                )
            }
        }
    }
}

@Composable
fun ProphetStoriesStudioView(
    story: ProphetStory?,
    availableStories: List<ProphetStory>,
    isLoading: Boolean,
    isStorySaved: Boolean,
    isGeneratingQuiz: Boolean,
    language: AppLanguage,
    onLoadStory: (String) -> Unit,
    onBookmarkStory: (ProphetStory) -> Unit,
    onQuizOnStory: (ProphetStory) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val prophets = if (availableStories.isNotEmpty()) {
        availableStories.map { s -> s.localizedName(language) to s.prophetNameEn }
    } else if (language == AppLanguage.BANGLA) {
        listOf(
            "আদম (আ.)" to "Prophet Adam (AS)",
            "নূহ (আ.)" to "Prophet Nuh (AS)",
            "ইবরাহীম (আ.)" to "Prophet Ibrahim (AS)",
            "ইসমাঈল (আ.)" to "Prophet Ismail (AS)",
            "ইউসুফ (আ.)" to "Prophet Yusuf (AS)",
            "মূসা (আ.)" to "Prophet Musa (AS)",
            "দাউদ (আ.)" to "Prophet Dawud (AS)",
            "সুলাইমান (আ.)" to "Prophet Sulaiman (AS)",
            "ইউনুস (আ.)" to "Prophet Yunus (AS)",
            "ঈসা (আ.)" to "Prophet Isa (AS)",
            "মুহাম্মাদ ﷺ" to "Prophet Muhammad (SAW)"
        )
    } else {
        listOf(
            "Adam (AS)" to "Prophet Adam (AS)",
            "Nuh (AS)" to "Prophet Nuh (AS)",
            "Ibrahim (AS)" to "Prophet Ibrahim (AS)",
            "Ismail (AS)" to "Prophet Ismail (AS)",
            "Yusuf (AS)" to "Prophet Yusuf (AS)",
            "Musa (AS)" to "Prophet Musa (AS)",
            "Dawud (AS)" to "Prophet Dawud (AS)",
            "Sulaiman (AS)" to "Prophet Sulaiman (AS)",
            "Yunus (AS)" to "Prophet Yunus (AS)",
            "Isa (AS)" to "Prophet Isa (AS)",
            "Muhammad ﷺ" to "Prophet Muhammad (SAW)"
        )
    }

    var selectedProphetQuery by rememberSaveable { mutableStateOf(prophets.firstOrNull()?.second ?: "Prophet Adam (AS)") }
    var customProphet by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "story_picker") {
            TactileSurfaceCard(
                containerColor = SoftSurface,
                borderColor = SubtleBorder
            ) {
                Text(
                    text = strings.aiProphetLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(prophets) { (label, query) ->
                        val isChipSelected = customProphet.isBlank() && (
                            story?.prophetNameEn.equals(query, ignoreCase = true) ||
                                (story == null && selectedProphetQuery.equals(query, ignoreCase = true))
                            )
                        FilterChip(
                            selected = isChipSelected,
                            onClick = {
                                selectedProphetQuery = query
                                customProphet = ""
                                onLoadStory(query)
                            },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MintTintSurface,
                                selectedLabelColor = EmeraldDark
                            )
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = customProphet,
                    onValueChange = { customProphet = it },
                    placeholder = { Text(strings.aiProphetCustomPlaceholder) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_prophet_input")
                )
                Spacer(Modifier.height(10.dp))
                TactilePrimaryButton(
                    text = if (isLoading) strings.aiGeneratingKnowledge else strings.aiReadStoryButton,
                    icon = Icons.Rounded.AutoStories,
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "ai_read_story_button",
                    onClick = {
                        onLoadStory(customProphet.trim().ifBlank { selectedProphetQuery })
                    }
                )
            }
        }

        if (isLoading) {
            item(key = "story_loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = EmeraldPrimary)
                        Spacer(Modifier.height(10.dp))
                        Text(strings.aiGeneratingKnowledge, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        } else if (story == null) {
            item(key = "story_empty") {
                EmptyStateCard(
                    icon = Icons.Rounded.AutoStories,
                    title = strings.aiModeStories,
                    body = strings.aiStoriesEmptyHint
                )
            }
        } else {
            item(key = "story_header") {
                TactileSurfaceCard(
                    containerColor = MintTintSurface,
                    borderColor = MintBorder,
                    cornerRadius = 22.dp
                ) {
                    if (story.primaryReference.isNotBlank()) {
                        Surface(shape = RoundedCornerShape(8.dp), color = PureWhite) {
                            Text(
                                text = story.primaryReference,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = GoldAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    Text(
                        text = story.localizedName(language),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldDark
                    )
                    Text(
                        text = story.localizedTitle(language),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = story.localizedSummary(language),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            items(story.chapters) { chapter ->
                TactileSurfaceCard(
                    containerColor = SoftSurface,
                    borderColor = SubtleBorder
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = chapter.localizedHeading(language),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldDark,
                            modifier = Modifier.weight(1f)
                        )
                        if (chapter.quranRef.isNotBlank()) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = chapter.quranRef,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = GoldAccent
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = chapter.localizedStory(language),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
            }

            val lessons = story.localizedLessons(language)
            if (lessons.isNotEmpty()) {
                item(key = "story_lessons") {
                    TactileSurfaceCard(
                        containerColor = GoldSoft,
                        borderColor = GoldBorder
                    ) {
                        Text(
                            text = strings.aiKeyLessonsTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(8.dp))
                        lessons.forEach { lesson ->
                            Row(
                                modifier = Modifier.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = lesson,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            item(key = "story_actions") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TactilePrimaryButton(
                        text = if (isGeneratingQuiz) strings.aiGeneratingKnowledge else strings.aiQuizMeProphet,
                        icon = Icons.Rounded.Quiz,
                        enabled = !isGeneratingQuiz,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "ai_quiz_me_prophet_button",
                        onClick = { onQuizOnStory(story) }
                    )
                    TactileOutlinedButton(
                        text = if (isStorySaved) strings.savedInVault else strings.aiSaveStoryVault,
                        icon = if (isStorySaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        borderColor = EmeraldPrimary,
                        contentColor = EmeraldPrimary,
                        onClick = { onBookmarkStory(story) },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "ai_save_story_vault_button"
                    )
                }
            }
        }
    }
}

@Composable
fun AiQuizStudioView(
    isGenerating: Boolean,
    language: AppLanguage,
    onGenerateQuiz: (String, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val topics = if (language == AppLanguage.BANGLA) {
        listOf(
            "নবীদের কাহিনী (কাসাসুল আম্বিয়া)" to "Stories of the Prophets (Qisas al-Anbiya)",
            "সহীহ হাদীস ও সুন্নাহ" to "Sahih Hadith & Sunnah",
            "কুরআন ও তাফসীর" to "Noble Quran & Tafsir",
            "রাসূলুল্লাহ ﷺ-এর সীরাত" to "Seerah of Prophet Muhammad (SAW)",
            "নামাজ, রোজা, জাকাত ও হজ" to "Fiqh & Pillars of Islam",
            "সাহাবাদের জীবনী" to "Companions of the Prophet (Sahaba)",
            "দোয়া ও জিকির" to "Daily Dua & Adhkar",
            "ইসলামিক আখলাক" to "Islamic Moral Character (Akhlaq)"
        )
    } else {
        listOf(
            "Stories of the Prophets" to "Stories of the Prophets (Qisas al-Anbiya)",
            "Sahih Hadith & Sunnah" to "Sahih Hadith & Sunnah",
            "Quran & Tafsir" to "Noble Quran & Tafsir",
            "Seerah of Prophet Muhammad ﷺ" to "Seerah of Prophet Muhammad (SAW)",
            "Salah & Daily Worship" to "Fiqh & Pillars of Islam",
            "Companions (Sahaba)" to "Companions of the Prophet (Sahaba)",
            "Dua & Adhkar" to "Daily Dua & Adhkar",
            "Character (Akhlaq)" to "Islamic Moral Character (Akhlaq)"
        )
    }

    var selectedTopic by rememberSaveable { mutableStateOf(topics.first().second) }
    var customTopic by rememberSaveable { mutableStateOf("") }
    var questionCount by rememberSaveable { mutableIntStateOf(6) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "ai_quiz_card") {
            TactileSurfaceCard(
                containerColor = SoftSurface,
                borderColor = MintBorder,
                cornerRadius = 22.dp
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(EmeraldPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Quiz, contentDescription = null, tint = PureWhite)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = strings.aiModeQuiz,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = strings.aiMuftiSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    text = strings.aiQuizTopicLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(topics) { (label, query) ->
                        FilterChip(
                            selected = selectedTopic == query && customTopic.isBlank(),
                            onClick = {
                                selectedTopic = query
                                customTopic = ""
                            },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MintTintSurface,
                                selectedLabelColor = EmeraldDark
                            )
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = customTopic,
                    onValueChange = { customTopic = it },
                    placeholder = { Text(strings.aiCustomTopicPlaceholder) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_quiz_topic_input")
                )

                Spacer(Modifier.height(14.dp))
                Text(
                    text = strings.aiQuizCountLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 8, 10).forEach { count ->
                        FilterChip(
                            selected = questionCount == count,
                            onClick = { questionCount = count },
                            label = { Text("$count") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldSoft,
                                selectedLabelColor = GoldAccent
                            )
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))
                TactilePrimaryButton(
                    text = if (isGenerating) strings.aiGeneratingKnowledge else strings.aiStartQuizButton,
                    icon = Icons.Rounded.PlayArrow,
                    enabled = !isGenerating,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "ai_start_quiz_button",
                    onClick = {
                        val finalTopic = customTopic.trim().ifBlank { selectedTopic }
                        onGenerateQuiz(finalTopic, questionCount)
                    }
                )
            }
        }
    }
}
