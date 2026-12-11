package com.example.ui.screens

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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Quiz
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.components.TactileSurfaceCard
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiMuftiScreen(
    viewModel: AiMuftiViewModel,
    language: AppLanguage,
    onLaunchAiQuiz: (Lesson, List<QuizQuestion>) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val activeMode by viewModel.activeMode.collectAsStateWithLifecycle()
    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()
    val messages by viewModel.messagesState.collectAsStateWithLifecycle()
    val pendingContext by viewModel.pendingContext.collectAsStateWithLifecycle()
    val isSending by viewModel.isSending.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val isMissingKey by viewModel.isMissingKey.collectAsStateWithLifecycle()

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
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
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
                border = BorderStroke(1.dp, SubtleBorder),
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
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MintTintSurface)
                                .border(1.dp, MintBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = strings.aiMuftiTitle,
                                style = MaterialTheme.typography.titleSmall,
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
                Triple(AiMuftiMode.HADITHS, strings.aiModeHadiths, Icons.Rounded.MenuBook),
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

            // Error or Missing Key banner
            if (isMissingKey) {
                TactileSurfaceCard(
                    containerColor = GoldSoft,
                    borderColor = GoldBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = strings.aiMuftiApiKeyMissing,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                }
            } else if (errorMessage != null) {
                TactileSurfaceCard(
                    containerColor = HeartSoft,
                    borderColor = HeartRed.copy(alpha = 0.4f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    onClick = { viewModel.clearError() }
                ) {
                    Text(
                        text = errorMessage!!,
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
                    // Attached Quiz Context Pill
                    if (pendingContext != null) {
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
                                        text = pendingContext!!.questionText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        maxLines = 2
                                    )
                                }
                                IconButton(onClick = { viewModel.clearContext() }) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, tint = TextSecondary)
                                }
                            }
                        }
                    }

                    // Messages List or Starter Prompts
                    if (messages.isEmpty()) {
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
                                    borderColor = MintBorder
                                ) {
                                    Text(
                                        text = strings.aiMuftiDisclaimer,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = EmeraldDark
                                    )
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
                                    Text(
                                        text = prompt,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = TextPrimary
                                    )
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
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(messages, key = { it.id.ifBlank { "${it.sender}_${it.text.hashCode()}" } }) { msg ->
                                ChatBubble(message = msg)
                            }
                            if (isSending) {
                                item(key = "sending_indicator") {
                                    Row(
                                        modifier = Modifier.padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = EmeraldPrimary
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = strings.loadingLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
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
                    sessions.forEach { session ->
                        SessionHistoryRow(
                            session = session,
                            onClick = {
                                viewModel.selectSession(session.id)
                                showHistorySheet = false
                            }
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ChatBubble(message: AiChatMessage) {
    val isUser = message.sender == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = if (isUser) EmeraldPrimary else SoftSurface,
            border = if (isUser) null else BorderStroke(1.dp, SubtleBorder),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            shadowElevation = 2.dp,
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isUser) PureWhite else TextPrimary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun SessionHistoryRow(
    session: AiChatSession,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SoftSurface,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = session.title.ifBlank { "Conversation" },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                maxLines = 1
            )
            if (session.contextSummary.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = session.contextSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}
