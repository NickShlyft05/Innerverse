package com.innerverse.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.innerverse.app.R
import com.innerverse.app.domain.model.AiEngineMode
import com.innerverse.app.domain.model.ChatMessage
import com.innerverse.app.domain.model.ChatRole
import com.innerverse.app.domain.model.MemoryRecord
import com.innerverse.app.domain.model.PrivacyLevel
import com.innerverse.app.ui.InnerverseUiState
import com.innerverse.app.ui.components.BadgeTone
import com.innerverse.app.ui.components.CosmicGlassCard
import com.innerverse.app.ui.components.CosmicPillBadge
import com.innerverse.app.ui.theme.LocalInnerverseColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompanionScreen(
    state: InnerverseUiState,
    prefillPrompt: String?,
    onConsumePrefill: () -> Unit,
    onSendMessage: (String) -> Unit,
    onRegenerateMessage: (ChatMessage) -> Unit,
    onSaveMemoryFromMessage: (ChatMessage, String, String, PrivacyLevel, Boolean) -> Unit,
    onOpenMemoryManager: () -> Unit,
    onSwitchToOfflineEngine: () -> Unit,
    onDismissAiError: () -> Unit,
    onClearChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalInnerverseColors.current
    var draft by remember { mutableStateOf("") }
    var messageForMemorySave by remember { mutableStateOf<ChatMessage?>(null) }
    var inspectedMemory by remember { mutableStateOf<MemoryRecord?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()

    LaunchedEffect(prefillPrompt) {
        if (!prefillPrompt.isNullOrBlank()) {
            draft = prefillPrompt
            onConsumePrefill()
        }
    }

    LaunchedEffect(state.chatMessages.size, state.isCompanionThinking) {
        if (state.chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(state.chatMessages.size - 1)
        }
    }

    val starterPrompts = listOf(
        "What emerging patterns do my reflections show?",
        "Help me think through a decision I feel uncertain about.",
        "Reflect on my symbolic Sun sign.",
        "Check in on my current exploration goals."
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
        ) {
            // Top Companion Status Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Companion",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CosmicPillBadge(
                            text = state.aiProviderName.ifBlank { "Local Reflective Engine" },
                            tone = BadgeTone.CELESTIAL
                        )
                        CosmicPillBadge(
                            text = if (state.preferences.companionContextEnabled) "Context On" else "Privacy Mode",
                            tone = if (state.preferences.companionContextEnabled) BadgeTone.GOLD else BadgeTone.NEUTRAL
                        )
                    }
                }
                if (state.chatMessages.isNotEmpty()) {
                    IconButton(
                        onClick = { showClearConfirm = true },
                        modifier = Modifier.testTag("companion_clear_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteSweep,
                            contentDescription = "Clear conversation",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Pending Gemini Candidate Memories Review Strip
            if (state.pendingMemoriesCount > 0) {
                Surface(
                    color = ext.goldAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ext.goldAccent.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clickable { onOpenMemoryManager() }
                        .testTag("companion_pending_memories_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${state.pendingMemoriesCount} candidate ${if (state.pendingMemoriesCount == 1) "memory" else "memories"} awaiting confirmation",
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.goldText,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Review →",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Transparent AI Error Banner
            state.aiErrorMessage?.let { err ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("companion_ai_error_banner")
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (state.preferences.aiEngineMode == AiEngineMode.GEMINI_CLOUD) {
                                TextButton(onClick = onSwitchToOfflineEngine) {
                                    Text("Switch to Offline Engine")
                                }
                            }
                            TextButton(onClick = onDismissAiError) {
                                Text("Dismiss")
                            }
                        }
                    }
                }
            }

            // Conversation list or empty sanctuary view
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.chatMessages.isEmpty()) {
                    item {
                        val isGemini = state.preferences.aiEngineMode == AiEngineMode.GEMINI_CLOUD
                        CosmicGlassCard(
                            accentBorder = true,
                            modifier = Modifier.testTag("companion_empty_card")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = ext.goldText
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isGemini) "Gemini Reflective Dialogue" else "Offline Reflective Dialogue",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (isGemini) {
                                    "Powered by Firebase AI Logic & App Check. MemoryRetriever sends only the most relevant facts, confirmed memories, and working hypotheses for each turn—and any proposed memories require your confirmation."
                                } else {
                                    "Powered locally by OfflineDemoAiProvider. Replies draw selectively on your saved onboarding facts, discovery hypotheses, and confirmed memories—zero cloud calls."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "BEGIN WITH A PROMPT",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.goldText
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                starterPrompts.forEachIndexed { idx, prompt ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSendMessage(prompt) }
                                            .testTag("companion_starter_$idx"),
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                    ) {
                                        Text(
                                            text = prompt,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                items(state.chatMessages, key = { it.id }) { msg ->
                    val linkedMemory = msg.savedMemoryId?.let { id ->
                        state.memories.firstOrNull { it.id == id }
                    }
                    ChatMessageBubble(
                        message = msg,
                        linkedMemory = linkedMemory,
                        isBusy = state.isCompanionThinking,
                        onRegenerate = { onRegenerateMessage(msg) },
                        onSaveMemoryClick = { messageForMemorySave = msg },
                        onInspectMemoryClick = { mem -> inspectedMemory = mem }
                    )
                }

                if (state.isCompanionThinking) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = ext.highContrastVioletText
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (state.preferences.aiEngineMode == AiEngineMode.GEMINI_CLOUD) {
                                    "Reflecting with Gemini & selective memory..."
                                } else {
                                    "Reflecting with local context..."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Message composer
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("Share a thought or question...") },
                        maxLines = 4,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("companion_message_input")
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    IconButton(
                        onClick = {
                            if (draft.isNotBlank()) {
                                val toSend = draft
                                draft = ""
                                onSendMessage(toSend)
                            }
                        },
                        enabled = draft.isNotBlank() && !state.isCompanionThinking,
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                color = if (draft.isNotBlank()) ext.violetFill else MaterialTheme.colorScheme.surfaceVariant,
                                shape = CircleShape
                            )
                            .testTag("companion_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = stringResource(R.string.cd_send_message),
                            tint = if (draft.isNotBlank()) Color(0xFFF5F3FF) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    // Save Memory Dialog
    messageForMemorySave?.let { msg ->
        SaveMemoryDialog(
            initialCategory = msg.suggestedMemoryCategory ?: "Reflection",
            initialContent = msg.suggestedMemoryContent ?: msg.content.take(180),
            onDismiss = { messageForMemorySave = null },
            onSave = { category, content, privacy, confirm ->
                onSaveMemoryFromMessage(msg, category, content, privacy, confirm)
                messageForMemorySave = null
            }
        )
    }

    // Inspect Memory Dialog
    inspectedMemory?.let { mem ->
        AlertDialog(
            onDismissRequest = { inspectedMemory = null },
            title = { Text("Saved Memory · ${mem.category}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = mem.content,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CosmicPillBadge(mem.source.displayName, tone = BadgeTone.CELESTIAL)
                        CosmicPillBadge(mem.confidenceLabel.displayName, tone = BadgeTone.GOLD)
                        CosmicPillBadge(
                            if (mem.isConfirmed) "Confirmed" else "Unconfirmed",
                            tone = if (mem.isConfirmed) BadgeTone.VIOLET else BadgeTone.NEUTRAL
                        )
                    }
                    Text(
                        text = "Evidence: ${mem.evidence}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Privacy: ${mem.privacyLevel.displayName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectedMemory = null }) {
                    Text("Close")
                }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear conversation history?") },
            text = {
                Text("This clears all Companion chat messages stored locally in Room. Saved memories and discovery responses remain untouched.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        onClearChat()
                    }
                ) {
                    Text("Clear Chat")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    linkedMemory: MemoryRecord?,
    isBusy: Boolean,
    onRegenerate: () -> Unit,
    onSaveMemoryClick: () -> Unit,
    onInspectMemoryClick: (MemoryRecord) -> Unit
) {
    val ext = LocalInnerverseColors.current
    val isUser = message.role == ChatRole.USER

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .testTag("chat_bubble_${message.id}"),
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isUser) 20.dp else 6.dp,
                bottomEnd = if (isUser) 6.dp else 20.dp
            ),
            color = if (isUser) {
                ext.violetFill.copy(alpha = if (ext.isDark) 0.30f else 0.14f)
            } else {
                ext.glassSurface
            },
            border = BorderStroke(
                1.dp,
                if (isUser) ext.electricAccent.copy(alpha = 0.48f) else ext.glassBorder
            )
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (!isUser && message.referencedSignals.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        message.referencedSignals.forEach { signal ->
                            CosmicPillBadge(signal, tone = BadgeTone.NEUTRAL)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isUser && message.sourcePrompt != null) {
                        TextButton(
                            onClick = onRegenerate,
                            enabled = !isBusy,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("chat_regenerate_${message.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = stringResource(R.string.cd_regenerate_message),
                                modifier = Modifier.size(16.dp),
                                tint = ext.highContrastCelestialText
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (message.regenerationCount > 0) "Regenerate (${message.regenerationCount + 1})" else "Regenerate",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.highContrastCelestialText
                            )
                        }
                    }

                    if (linkedMemory != null) {
                        TextButton(
                            onClick = { onInspectMemoryClick(linkedMemory) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("chat_inspect_memory_${message.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.BookmarkAdded,
                                contentDescription = stringResource(R.string.cd_inspect_memory),
                                modifier = Modifier.size(16.dp),
                                tint = ext.goldText
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Inspect Memory",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.goldText
                            )
                        }
                    } else {
                        TextButton(
                            onClick = onSaveMemoryClick,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("chat_save_memory_${message.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.BookmarkAdd,
                                contentDescription = stringResource(R.string.cd_save_memory),
                                modifier = Modifier.size(16.dp),
                                tint = ext.highContrastVioletText
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Save Memory",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.highContrastVioletText
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SaveMemoryDialog(
    initialCategory: String,
    initialContent: String,
    onDismiss: () -> Unit,
    onSave: (String, String, PrivacyLevel, Boolean) -> Unit
) {
    val ext = LocalInnerverseColors.current
    var category by remember { mutableStateOf(initialCategory) }
    var content by remember { mutableStateOf(initialContent) }
    var privacy by remember { mutableStateOf(PrivacyLevel.COMPANION_CONTEXT) }
    var confirmed by remember { mutableStateOf(true) }

    val quickCategories = listOf("Reflection", "Intention", "Preference", "Emotional Signal", "Decision Pattern")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save to Local Memory") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    quickCategories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Memory note") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Mark as confirmed", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = confirmed, onCheckedChange = { confirmed = it })
                }
                Text(
                    text = "Privacy: ${privacy.displayName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.highContrastCelestialText,
                    modifier = Modifier.clickable {
                        privacy = when (privacy) {
                            PrivacyLevel.COMPANION_CONTEXT -> PrivacyLevel.PRIVATE_DEVICE_ONLY
                            PrivacyLevel.PRIVATE_DEVICE_ONLY -> PrivacyLevel.EXPORTABLE
                            PrivacyLevel.EXPORTABLE -> PrivacyLevel.COMPANION_CONTEXT
                        }
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(category, content, privacy, confirmed) },
                enabled = content.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ext.violetFill, contentColor = Color(0xFFF5F3FF))
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
