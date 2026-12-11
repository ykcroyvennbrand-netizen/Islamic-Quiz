package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.NoticeItem
import com.example.data.model.NotificationItem
import com.example.data.model.UiState
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.TactileSurfaceCard
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MintBorder
import com.example.ui.theme.MintTintSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftSurface
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun NotificationsScreen(
    notificationsState: UiState<List<NotificationItem>>,
    noticesState: UiState<List<NoticeItem>>,
    language: AppLanguage,
    onMarkRead: (NotificationItem) -> Unit,
    onMarkAllRead: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val strings = LocalStrings.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite)
            .safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                }
                Text(
                    text = strings.notificationsTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
            TextButton(onClick = onMarkAllRead) {
                Text(strings.markAllRead, color = EmeraldPrimary)
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (notificationsState) {
                is UiState.Loading -> {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = EmeraldPrimary)
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Notifications,
                            title = strings.notificationsTitle,
                            body = notificationsState.message
                        )
                    }
                }
                is UiState.Success -> {
                    val items = notificationsState.data
                    val notices = (noticesState as? UiState.Success)?.data.orEmpty()
                    if (items.isEmpty() && notices.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Notifications,
                                title = strings.notificationsEmptyTitle,
                                body = strings.notificationsEmptyBody
                            )
                        }
                    } else {
                        items(items, key = { it.id }) { item ->
                            val icon = when (item.type) {
                                "STREAK_REMINDER" -> Icons.Rounded.LocalFireDepartment
                                "NEW_LESSON" -> Icons.Rounded.MenuBook
                                "CHALLENGE" -> Icons.Rounded.EmojiEvents
                                else -> Icons.Rounded.Campaign
                            }
                            val tint = when (item.type) {
                                "STREAK_REMINDER", "CHALLENGE" -> GoldAccent
                                else -> EmeraldPrimary
                            }
                            TactileSurfaceCard(
                                containerColor = if (item.read) SoftSurface else MintTintSurface,
                                borderColor = if (item.read) SubtleBorder else MintBorder,
                                onClick = { if (!item.read) onMarkRead(item) }
                            ) {
                                Row(verticalAlignment = Alignment.Top) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(PureWhite),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(icon, contentDescription = null, tint = tint)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.localizedTitle(language),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = item.localizedMessage(language),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
