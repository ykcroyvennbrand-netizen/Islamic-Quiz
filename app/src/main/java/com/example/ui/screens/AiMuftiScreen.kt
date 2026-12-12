package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AiChatMessage
import com.example.data.model.AiChatSession
import com.example.data.model.Lesson
import com.example.data.model.QuizQuestion
import com.example.data.model.UiState
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MuftiFormattedMessage
import com.example.ui.components.TactileSurfaceCard
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.HeartRed
import com.example.ui.theme.HeartSoft
import com.example.ui.theme.MintBorder
import com.example.ui.theme.MintTintSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftSurface
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AiMuftiMode
import com.example.ui.viewmodel.AiMuftiViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiMuftiScreen(
    viewModel: AiMuftiViewModel,
    language: AppLanguage,
    onLaunchAiQuiz: (Lesson, List<QuizQuestion>) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val activeMode by viewModel.activeMode.collectAsStateWithLifecycle()
    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()
    val messages by viewModel.messagesState.collectAsStateWithLifecycle()
    val pendingContext by viewModel.pendingContext.collectAsStateWithLifecycle()
    val isSending by viewModel.isSending.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val followUpSuggestions by viewModel.followUpSuggestions.collectAsStateWithLifecycle()
    val savedMessageIds by viewModel.savedMessageIds.collectAsStateWithLifecycle()

    val hadiths by viewModel.hadithList.collectAsStateWithLifecycle()
    val activeHadithTopic by viewModel.activeHadithTopic.collectAsStateWithLifecycle()
    val isLoadingHadiths by viewModel.isLoadingHadiths.collectAsStateWithLifecycle()
    val savedHadithIds by viewModel.savedHadithIds.collectAsStateWithLifecycle()

    val prophetStory by viewModel.prophetStory.collectAsStateWithLifecycle()
    val availableStories by viewModel.availableStories.collectAsStateWithLifecycle()
    val isLoadingStory by viewModel.isLoadingStory.collectAsStateWithLifecycle()
    val isCurrentStorySaved by viewModel.isCurrentStorySaved.collectAsStateWithLifecycle()
    val isGeneratingQuiz by viewModel.isGeneratingQuiz.collectAsStateWithLifecycle()

    var inputText by rememberSaveable { mutableStateOf("") }
    var showHistorySheet by remember { mutableStateOf(false) }
    var pendingDeleteSession by remember { mutableStateOf<AiChatSession?>(null) }
    val listState = rememberLazyListState()

    LaunchedEffect(activeMode, messages.size, isSending) {
        if (activeMode == AiMuftiMode.ASK && messages.isNotEmpty()) {
            runCatching { listState.animateScrollToItem(messages.lastIndex) }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PureWhite)
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
        ) {
            // Header strip
            Surface(
                color = SoftSurface,
                border = BorderStroke(1.dp, MintBorder),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(EmeraldPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Mosque,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = strings.aiMuftiTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (viewModel.isLiveAiAvailable) EmeraldSoft else GoldSoft
                                ) {
                                    Text(
                                        text = if (viewModel.isLiveAiAvailable) strings.aiMuftiLiveBadge else strings.aiMuftiScholarBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (viewModel.isLiveAiAvailable) EmeraldDark else GoldAccent,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = strings.aiMuftiSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row {
                        IconButton(
                            onClick = { showHistorySheet = true },
                            modifier = Modifier.testTag("ai_mufti_history_button")
                        ) {
                            Icon(
                                Icons.Rounded.History,
                                contentDescription = strings.aiMuftiHistory,
                                tint = TextPrimary
                            )
                        }
                        IconButton(
                            onClick = {
                                viewModel.setMode(AiMuftiMode.ASK)
                                viewModel.startNewSession()
                            },
                            modifier = Modifier.testTag("ai_mufti_new_chat_button")
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = strings.aiMuftiNewChat,
                                tint = EmeraldPrimary
                            )
                        }
                    }
                }
            }

            // Mode switcher: Ask Mufti | Hadiths | Nabi Stories | AI Quiz
            val modes = listOf(
                Triple(AiMuftiMode.ASK, strings.aiModeAsk, Icons.Rounded.AutoAwesome),
                Triple(AiMuftiMode.HADITHS, strings.aiModeHadiths, Icons.AutoMirrored.Rounded.MenuBook),
                Triple(AiMuftiMode.STORIES, strings.aiModeStories, Icons.Rounded.AutoStories),
                Triple(AiMuftiMode.QUIZ, strings.aiModeQuiz, Icons.Rounded.Quiz)
            )
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(modes) { (mode, label, icon) ->
                    val selected = activeMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.setMode(mode) },
                        leadingIcon = {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(label, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MintTintSurface,
                            selectedLabelColor = EmeraldDark,
                            selectedLeadingIconColor = EmeraldPrimary
                        ),
                        modifier = Modifier.testTag("ai_mode_${mode.name.lowercase()}")
                    )
                }
            }

            errorMessage?.let { errText ->
                TactileSurfaceCard(
                    containerColor = HeartSoft,
                    borderColor = HeartRed.copy(alpha = 0.4f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    onClick = { viewModel.clearError() }
                ) {
                    Text(
                        text = errText,
                        style = MaterialTheme.typography.bodySmall,
                        color = HeartRed
                    )
                }
            }

            when (activeMode) {
                AiMuftiMode.HADITHS -> {
                    HadithLibraryStudioView(
                        hadiths = hadiths,
                        activeTopic = activeHadithTopic,
                        isLoading = isLoadingHadiths,
                        savedIds = savedHadithIds,
                        language = language,
                        onLoadTopic = { topic, append -> viewModel.fetchHadiths(topic, append) },
                        onBookmark = { viewModel.bookmarkGeneratedHadith(it) },
                        onAskMufti = { ctx -> viewModel.attachContext(ctx) },
                        modifier = Modifier.weight(1f)
                    )
                }

                AiMuftiMode.STORIES -> {
                    ProphetStoriesStudioView(
                        story = prophetStory,
                        availableStories = availableStories,
                        isLoading = isLoadingStory,
                        isStorySaved = isCurrentStorySaved,
                        isGeneratingQuiz = isGeneratingQuiz,
                        language = language,
                        onLoadStory = { name -> viewModel.fetchProphetStory(name) },
                        onBookmarkStory = { viewModel.bookmarkProphetStory(it) },
                        onQuizOnStory = { story ->
                            val topic = "Story of ${story.prophetNameEn} (${story.titleEn})"
                            viewModel.generateAndStartQuiz(topic, 5, onLaunchAiQuiz)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                AiMuftiMode.QUIZ -> {
                    AiQuizStudioView(
                        isGenerating = isGeneratingQuiz,
                        language = language,
                        onGenerateQuiz = { topic, count ->
                            viewModel.generateAndStartQuiz(topic, count, onLaunchAiQuiz)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                AiMuftiMode.ASK -> {
                    // Attached Quiz / Hadith Context Pill
                    pendingContext?.let { ctx ->
                        Surface(
                            color = GoldSoft,
                            border = BorderStroke(1.dp, GoldBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.aiMuftiContextAttached,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldAccent
                                    )
                                    Text(
                                        text = ctx.questionText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        maxLines = 2
                                    )
                                }
                                IconButton(onClick = { viewModel.clearContext() }) {
                                    Icon(Icons.Rounded.Close, contentDescription = strings.cancelButton, tint = TextSecondary)
                                }
                            }
                        }
                    }

                    // Messages List or Scholarly Welcome Screen
                    if (messages.isEmpty()) {
                        val topicQuickChips = if (language == AppLanguage.BANGLA) {
                            listOf(
                                "ওযু ও নামাজ" to "ওযু ও নামাজের ফরজগুলো কুরআন ও হাদীসের দলিলসহ বলুন।",
                                "দুশ্চিন্তার দোয়া" to "দুশ্চিন্তা ও মানসিক অশান্তি দূর করার সহীহ দোয়া কী?",
                                "খাঁটি তাওবা" to "গুনাহ থেকে খাঁটি তাওবা করার সঠিক নিয়ম কী?",
                                "যাকাত ও হালাল" to "যাকাতের নিসাব কত এবং কীভাবে হিসাব করতে হয়?",
                                "রোজা ও রমজান" to "রোজা ভঙ্গের কারণ ও রমজানের ফজিলত কী?",
                                "পিতামাতা ও পরিবার" to "ইসলামে পিতামাতার অধিকার ও দোয়া কী?"
                            )
                        } else {
                            listOf(
                                "Wudu & Salah" to "Explain the pillars of Wudu and Salah with Quran and Hadith evidence.",
                                "Dua for Peace" to "What are authentic Duas for anxiety, stress, and peace of heart?",
                                "Sincere Tawbah" to "How do I make sincere Tawbah and seek Allah's forgiveness?",
                                "Zakat & Halal" to "How do I calculate Zakat and what is the ruling on Riba?",
                                "Fasting & Ramadan" to "What breaks a fast in Ramadan and what are the rules?",
                                "Parents & Family" to "What are the rights of parents and family in Islam?"
                            )
                        }

                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                TactileSurfaceCard(
                                    containerColor = MintTintSurface,
                                    borderColor = MintBorder,
                                    cornerRadius = 20.dp
                                ) {
                                    Text(
                                        text = strings.aiMuftiWelcomeTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldDark
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = strings.aiMuftiWelcomeBody,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = strings.aiMuftiDisclaimer,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }

                            item {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(topicQuickChips) { (chipLabel, fullPrompt) ->
                                        AssistChip(
                                            onClick = { viewModel.sendMessage(fullPrompt, language) },
                                            label = { Text(chipLabel, fontWeight = FontWeight.SemiBold) },
                                            colors = AssistChipDefaults.assistChipColors(
                                                containerColor = PureWhite,
                                                labelColor = EmeraldDark
                                            ),
                                            border = BorderStroke(1.dp, MintBorder)
                                        )
                                    }
                                }
                            }

                            val starters = listOf(
                                strings.aiMuftiStarter1,
                                strings.aiMuftiStarter2,
                                strings.aiMuftiStarter3
                            )
                            items(starters) { prompt ->
                                TactileSurfaceCard(
                                    containerColor = SoftSurface,
                                    borderColor = SubtleBorder,
                                    onClick = { viewModel.sendMessage(prompt, language) }
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = GoldAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = prompt,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            itemsIndexed(
                                items = messages,
                                key = { idx, msg -> "${msg.id.ifBlank { msg.sender }}_$idx" }
                            ) { _, msg ->
                                val msgKey = msg.id.ifBlank { msg.text.hashCode().toString() }
                                ChatBubble(
                                    message = msg,
                                    isSaved = savedMessageIds.contains(msgKey),
                                    onCopy = {
                                        val cleanCopy = msg.text
                                            .replace("### ", "")
                                            .replace("## ", "")
                                            .replace("**", "")
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        clipboard?.setPrimaryClip(ClipData.newPlainText("Mufti Guidance", cleanCopy))
                                    },
                                    onSaveToVault = { viewModel.bookmarkMuftiReply(msg, language) }
                                )
                            }

                            if (isSending) {
                                item(key = "sending_indicator") {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MintTintSurface,
                                        border = BorderStroke(1.dp, MintBorder),
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = EmeraldPrimary
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = strings.aiMuftiThinking,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = EmeraldDark,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            } else if (followUpSuggestions.isNotEmpty()) {
                                item(key = "follow_up_chips") {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(top = 4.dp)
                                    ) {
                                        Text(
                                            text = strings.aiMuftiFollowUpLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = TextSecondary
                                        )
                                        followUpSuggestions.forEach { suggestion ->
                                            Surface(
                                                onClick = { viewModel.sendMessage(suggestion, language) },
                                                shape = RoundedCornerShape(14.dp),
                                                color = PureWhite,
                                                border = BorderStroke(1.dp, MintBorder)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.AutoAwesome,
                                                        contentDescription = null,
                                                        tint = EmeraldPrimary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        text = suggestion,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.Medium,
                                                        color = EmeraldDark
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Input Row
                    Surface(
                        color = PureWhite,
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.dp, SubtleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = inputText,
                                onValueChange = { inputText = it },
                                placeholder = { Text(strings.aiMuftiPlaceholder) },
                                maxLines = 4,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ai_mufti_input")
                            )
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                onClick = {
                                    val text = inputText.trim()
                                    if (text.isNotBlank() && !isSending) {
                                        inputText = ""
                                        viewModel.sendMessage(text, language)
                                    }
                                },
                                shape = CircleShape,
                                color = if (inputText.isNotBlank() && !isSending) EmeraldPrimary else SubtleBorder,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("ai_mufti_send_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = strings.aiMuftiSend,
                                        tint = PureWhite,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            containerColor = PureWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = strings.aiMuftiHistory,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(Modifier.height(12.dp))
                val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()
                if (sessions.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Rounded.History,
                        title = strings.aiMuftiHistory,
                        body = strings.aiMuftiNoHistory
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(
                            items = sessions,
                            key = { idx, s -> "${s.id.ifBlank { "session" }}_$idx" }
                        ) { _, session ->
                            SessionHistoryRow(
                                session = session,
                                onClick = {
                                    viewModel.selectSession(session.id)
                                    showHistorySheet = false
                                },
                                onDelete = { pendingDeleteSession = session }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    pendingDeleteSession?.let { targetSession ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSession = null },
            containerColor = PureWhite,
            title = { Text(strings.confirmDeleteTitle) },
            text = { Text(strings.confirmDeleteMessage) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteSession(targetSession.id)
                        pendingDeleteSession = null
                    }
                ) {
                    Text(strings.deleteButton, color = HeartRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSession = null }) {
                    Text(strings.cancelButton)
                }
            }
        )
    }
}

@Composable
private fun ChatBubble(
    message: AiChatMessage,
    isSaved: Boolean,
    onCopy: () -> Unit,
    onSaveToVault: () -> Unit
) {
    val strings = LocalStrings.current
    val isUser = message.sender == "user"
    var justCopied by remember(message.id) { mutableStateOf(false) }

    LaunchedEffect(justCopied) {
        if (justCopied) {
            delay(1800)
            justCopied = false
        }
    }

    if (isUser) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                color = EmeraldPrimary,
                shape = RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomStart = 18.dp,
                    bottomEnd = 4.dp
                ),
                shadowElevation = 2.dp,
                modifier = Modifier.widthIn(max = 310.dp)
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PureWhite,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxWidth()) {
            Surface(
                color = SoftSurface,
                border = BorderStroke(1.dp, MintBorder),
                shape = RoundedCornerShape(
                    topStart = 6.dp,
                    topEnd = 20.dp,
                    bottomStart = 20.dp,
                    bottomEnd = 20.dp
                ),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(EmeraldPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Mosque,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = strings.aiMuftiTitle,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldDark
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    MuftiFormattedMessage(rawText = message.text)

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = {
                                onCopy()
                                justCopied = true
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = PureWhite,
                            border = BorderStroke(1.dp, SubtleBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (justCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                    contentDescription = strings.aiMuftiCopy,
                                    tint = if (justCopied) EmeraldPrimary else TextSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (justCopied) strings.aiMuftiCopied else strings.aiMuftiCopy,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (justCopied) EmeraldPrimary else TextSecondary
                                )
                            }
                        }

                        Surface(
                            onClick = onSaveToVault,
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSaved) MintTintSurface else PureWhite,
                            border = BorderStroke(1.dp, if (isSaved) EmeraldPrimary else SubtleBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = strings.saveToVault,
                                    tint = if (isSaved) EmeraldPrimary else TextSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (isSaved) strings.savedInVault else strings.saveToVault,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSaved) EmeraldPrimary else TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionHistoryRow(
    session: AiChatSession,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalStrings.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SoftSurface,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session.title.ifBlank { "Conversation" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (session.contextSummary.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = session.contextSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = strings.deleteButton,
                    tint = HeartRed
                )
            }
        }
    }
}
