package com.innerverse.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.innerverse.app.domain.model.MemoryRecord
import com.innerverse.app.domain.model.PersonalityHypothesis
import com.innerverse.app.domain.model.PrivacyLevel
import com.innerverse.app.ui.InnerverseUiState
import com.innerverse.app.ui.components.BadgeTone
import com.innerverse.app.ui.components.CosmicGlassCard
import com.innerverse.app.ui.components.CosmicPillBadge
import com.innerverse.app.ui.components.SpectrumBar
import com.innerverse.app.ui.theme.LocalInnerverseColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private enum class MemoryManagerTab(val label: String) {
    PENDING("Pending Review"),
    CONFIRMED("Confirmed"),
    ALL("All Memories"),
    HYPOTHESES("AI Hypotheses")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemoryManagerScreen(
    state: InnerverseUiState,
    onNavigateBack: () -> Unit,
    onAddManualMemory: (String, String, PrivacyLevel) -> Unit,
    onConfirmMemory: (MemoryRecord) -> Unit,
    onToggleMemoryConfirmed: (MemoryRecord) -> Unit,
    onEditMemory: (Long, String, String, PrivacyLevel) -> Unit,
    onRejectMemory: (Long) -> Unit,
    onCycleMemoryPrivacy: (MemoryRecord) -> Unit,
    onDeleteMemory: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalInnerverseColors.current
    var activeTab by remember {
        mutableStateOf(
            if (state.pendingMemoriesCount > 0) MemoryManagerTab.PENDING else MemoryManagerTab.ALL
        )
    }
    var editingMemory by remember { mutableStateOf<MemoryRecord?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val dateFormatter = remember {
        DateTimeFormatter.ofPattern("MMM d, HH:mm").withZone(ZoneId.systemDefault())
    }

    val pendingMemories = remember(state.memories) { state.memories.filter { !it.isConfirmed } }
    val confirmedMemories = remember(state.memories) { state.memories.filter { it.isConfirmed } }
    val displayedMemories = when (activeTab) {
        MemoryManagerTab.PENDING -> pendingMemories
        MemoryManagerTab.CONFIRMED -> confirmedMemories
        MemoryManagerTab.ALL -> state.memories
        MemoryManagerTab.HYPOTHESES -> emptyList()
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("memory_manager_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Text(
                            text = "Memory Manager",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Inspect, confirm, edit, or reject stored insights",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showAddDialog = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("memory_manager_add_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add")
                }
            }

            // Filter tabs
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .testTag("memory_manager_tabs")
            ) {
                items(MemoryManagerTab.entries) { tab ->
                    val count = when (tab) {
                        MemoryManagerTab.PENDING -> pendingMemories.size
                        MemoryManagerTab.CONFIRMED -> confirmedMemories.size
                        MemoryManagerTab.ALL -> state.memories.size
                        MemoryManagerTab.HYPOTHESES -> state.hypotheses.size
                    }
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text("${tab.label} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ext.violetFill.copy(alpha = 0.28f),
                            selectedLabelColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.testTag("memory_tab_${tab.name}")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Explanatory epistemic banner
                item {
                    CosmicGlassCard(
                        contentPadding = PaddingValues(14.dp),
                        accentBorder = activeTab == MemoryManagerTab.PENDING && pendingMemories.isNotEmpty()
                    ) {
                        val copy = when (activeTab) {
                            MemoryManagerTab.PENDING ->
                                "Gemini proposes candidate memories with isConfirmed = false. Unconfirmed candidates are never sent to AI context or synced to Firestore until you explicitly confirm them."
                            MemoryManagerTab.CONFIRMED ->
                                "Confirmed memories shape Companion context via MemoryRetriever (selecting only the most relevant items per turn). Set any memory to 'Device Only' to hide it from AI & cloud sync."
                            MemoryManagerTab.ALL ->
                                "Full vault of explicit and AI-proposed memories. Tap Edit to refine wording, toggle confirmation, cycle privacy, or delete permanently."
                            MemoryManagerTab.HYPOTHESES ->
                                "Every AI hypothesis carries explicit supporting evidence and an uncertainty note—no fabricated confidence percentages, and never auto-promoted to an established User Fact."
                        }
                        Text(
                            text = copy,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (activeTab == MemoryManagerTab.HYPOTHESES) {
                    if (state.hypotheses.isEmpty()) {
                        item {
                            CosmicGlassCard {
                                Text(
                                    text = "No AI hypotheses recorded yet. Answer reflections in Discover or chat with Companion to begin synthesizing tentative patterns.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(state.hypotheses, key = { it.dimension.name }) { hyp ->
                            HypothesisEvidenceCard(
                                hypothesis = hyp,
                                updatedLabel = dateFormatter.format(Instant.ofEpochMilli(hyp.updatedAt))
                            )
                        }
                    }
                } else {
                    if (displayedMemories.isEmpty()) {
                        item {
                            CosmicGlassCard(modifier = Modifier.testTag("memory_manager_empty_state")) {
                                Text(
                                    text = when (activeTab) {
                                        MemoryManagerTab.PENDING -> "No candidate memories awaiting review right now."
                                        MemoryManagerTab.CONFIRMED -> "No confirmed memories yet. Confirm a candidate or add a personal note."
                                        else -> "Your memory vault is empty."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(displayedMemories, key = { it.id }) { mem ->
                            ManagedMemoryCard(
                                memory = mem,
                                updatedLabel = dateFormatter.format(Instant.ofEpochMilli(mem.updatedAt)),
                                onConfirm = { onConfirmMemory(mem) },
                                onToggleConfirmed = { onToggleMemoryConfirmed(mem) },
                                onEdit = { editingMemory = mem },
                                onReject = { onRejectMemory(mem.id) },
                                onCyclePrivacy = { onCycleMemoryPrivacy(mem) },
                                onDelete = { onDeleteMemory(mem.id) }
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    editingMemory?.let { mem ->
        EditMemoryDialog(
            memory = mem,
            onDismiss = { editingMemory = null },
            onSave = { cat, content, privacy ->
                onEditMemory(mem.id, cat, content, privacy)
                editingMemory = null
            }
        )
    }

    if (showAddDialog) {
        AddMemoryDialogInline(
            onDismiss = { showAddDialog = false },
            onAdd = { cat, content, privacy ->
                onAddManualMemory(cat, content, privacy)
                showAddDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManagedMemoryCard(
    memory: MemoryRecord,
    updatedLabel: String,
    onConfirm: () -> Unit,
    onToggleConfirmed: () -> Unit,
    onEdit: () -> Unit,
    onReject: () -> Unit,
    onCyclePrivacy: () -> Unit,
    onDelete: () -> Unit
) {
    val ext = LocalInnerverseColors.current

    CosmicGlassCard(
        accentBorder = !memory.isConfirmed,
        contentPadding = PaddingValues(15.dp),
        modifier = Modifier.testTag("managed_memory_card_${memory.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CosmicPillBadge(memory.category, tone = BadgeTone.VIOLET)
                CosmicPillBadge(memory.source.displayName, tone = BadgeTone.CELESTIAL)
                CosmicPillBadge(
                    text = if (memory.isConfirmed) "Confirmed" else "Pending Review",
                    tone = if (memory.isConfirmed) BadgeTone.GOLD else BadgeTone.NEUTRAL
                )
            }
            Row {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("memory_edit_${memory.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = stringResource(R.string.cd_edit_memory),
                        tint = ext.highContrastCelestialText,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("memory_delete_${memory.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_memory),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = memory.content,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = "Evidence · ${memory.confidenceLabel.displayName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.goldText
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = memory.evidence,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Updated $updatedLabel",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clickable { onCyclePrivacy() }
                    .padding(vertical = 4.dp)
                    .testTag("memory_privacy_${memory.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = ext.highContrastCelestialText,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = memory.privacyLevel.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.highContrastCelestialText
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
        Spacer(modifier = Modifier.height(10.dp))

        if (!memory.isConfirmed) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onReject,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("memory_reject_${memory.id}")
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cd_reject_memory), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reject")
                }
                Button(
                    onClick = onConfirm,
                    colors = ButtonDefaults.buttonColors(containerColor = ext.violetFill, contentColor = Color(0xFFF5F3FF)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("memory_confirm_${memory.id}")
                ) {
                    Icon(Icons.Outlined.Check, contentDescription = stringResource(R.string.cd_confirm_memory), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Confirm")
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Verified,
                        contentDescription = null,
                        tint = ext.goldText,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Active in MemoryRetriever",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.goldText
                    )
                }
                TextButton(
                    onClick = onToggleConfirmed,
                    modifier = Modifier.testTag("memory_unconfirm_${memory.id}")
                ) {
                    Text("Move to Pending")
                }
            }
        }
    }
}

@Composable
private fun HypothesisEvidenceCard(
    hypothesis: PersonalityHypothesis,
    updatedLabel: String
) {
    val ext = LocalInnerverseColors.current
    CosmicGlassCard(
        accentBorder = true,
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.testTag("hypothesis_evidence_card_${hypothesis.dimension.name}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = ext.goldText,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = hypothesis.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            CosmicPillBadge("${hypothesis.responseCount} resp.", tone = BadgeTone.CELESTIAL)
        }

        Spacer(modifier = Modifier.height(6.dp))
        CosmicPillBadge(hypothesis.confidenceLabel.displayName, tone = BadgeTone.GOLD)

        Spacer(modifier = Modifier.height(10.dp))
        SpectrumBar(
            score = hypothesis.spectrumScore,
            lowLabel = hypothesis.dimension.lowPole,
            highLabel = hypothesis.dimension.highPole
        )

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = hypothesis.interpretation,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(10.dp))
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "SUPPORTING EVIDENCE",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.highContrastCelestialText
                )
                Text(
                    text = hypothesis.supportingEvidence,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                Text(
                    text = "UNCERTAINTY & EPISTEMIC NOTE",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.goldText
                )
                Text(
                    text = hypothesis.uncertaintyNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Updated $updatedLabel · Never auto-promoted to established User Fact",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EditMemoryDialog(
    memory: MemoryRecord,
    onDismiss: () -> Unit,
    onSave: (String, String, PrivacyLevel) -> Unit
) {
    val ext = LocalInnerverseColors.current
    var category by remember(memory.id) { mutableStateOf(memory.category) }
    var content by remember(memory.id) { mutableStateOf(memory.content) }
    var privacy by remember(memory.id) { mutableStateOf(memory.privacyLevel) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Memory") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Memory content") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Privacy: ${privacy.displayName} (tap to change)",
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
                onClick = { onSave(category, content, privacy) },
                enabled = content.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ext.violetFill, contentColor = Color(0xFFF5F3FF))
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddMemoryDialogInline(
    onDismiss: () -> Unit,
    onAdd: (String, String, PrivacyLevel) -> Unit
) {
    val ext = LocalInnerverseColors.current
    var category by remember { mutableStateOf("Personal Note") }
    var content by remember { mutableStateOf("") }
    var privacy by remember { mutableStateOf(PrivacyLevel.COMPANION_CONTEXT) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Local Memory") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("What would you like Innerverse to remember?") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Privacy: ${privacy.displayName} (tap to change)",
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
                onClick = { onAdd(category, content, privacy) },
                enabled = content.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ext.violetFill, contentColor = Color(0xFFF5F3FF))
            ) {
                Text("Save Memory")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
