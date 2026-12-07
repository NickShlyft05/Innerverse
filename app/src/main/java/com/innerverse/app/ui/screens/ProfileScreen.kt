package com.innerverse.app.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.ManageSearch
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.innerverse.app.R
import com.innerverse.app.domain.model.AiEngineMode
import com.innerverse.app.domain.model.CloudSyncStatus
import com.innerverse.app.domain.model.MemoryRecord
import com.innerverse.app.domain.model.PrivacyLevel
import com.innerverse.app.domain.model.ThemeMode
import com.innerverse.app.ui.InnerverseUiState
import com.innerverse.app.ui.OnboardingFormData
import com.innerverse.app.ui.components.BadgeTone
import com.innerverse.app.ui.components.CosmicGlassCard
import com.innerverse.app.ui.components.CosmicPillBadge
import com.innerverse.app.ui.components.InnerverseSectionHeader
import com.innerverse.app.ui.components.SpectrumBar
import com.innerverse.app.ui.theme.LocalInnerverseColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    state: InnerverseUiState,
    onUpdateFacts: (OnboardingFormData) -> Unit,
    onOpenMemoryManager: () -> Unit,
    onAddManualMemory: (String, String, PrivacyLevel) -> Unit,
    onToggleMemoryConfirmed: (MemoryRecord) -> Unit,
    onCycleMemoryPrivacy: (MemoryRecord) -> Unit,
    onDeleteMemory: (Long) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAiEngineMode: (AiEngineMode) -> Unit,
    onSetCompanionContextEnabled: (Boolean) -> Unit,
    onSetSymbolicCosmosEnabled: (Boolean) -> Unit,
    onToggleDemoProfile: (Boolean) -> Unit,
    onSignInWithGoogle: (Context) -> Unit,
    onSignOut: (Context) -> Unit,
    onSetCloudSyncEnabled: (Boolean) -> Unit,
    onSyncNow: () -> Unit,
    onPullFromCloud: () -> Unit,
    onRequestJsonExport: () -> Unit,
    onDismissJsonExport: () -> Unit,
    onResetAllData: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalInnerverseColors.current
    val context = LocalContext.current

    var showEditFactsDialog by remember { mutableStateOf(false) }
    var showAddMemoryDialog by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    val dateFormatter = remember {
        DateTimeFormatter.ofPattern("MMM d, HH:mm").withZone(ZoneId.systemDefault())
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                InnerverseSectionHeader(
                    eyebrow = "Local Data Sovereignty",
                    title = "Profile & Vault",
                    trailing = {
                        OutlinedButton(
                            onClick = { showEditFactsDialog = true },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("profile_edit_facts_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = stringResource(R.string.cd_edit_profile),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit Facts")
                        }
                    }
                )
            }

            // 1. Explicit User Facts
            item {
                CosmicGlassCard(
                    accentBorder = true,
                    modifier = Modifier.testTag("profile_facts_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "User Facts (Explicit)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        CosmicPillBadge("User Authored", tone = BadgeTone.VIOLET)
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    val visibleFacts = state.userFacts.filter { it.value.isNotBlank() && it.key != "birth_time_unknown" }
                    if (visibleFacts.isEmpty()) {
                        Text(
                            text = "No personal facts recorded yet. Tap 'Edit Facts' to add optional identity, birth coordinates, or goals.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            visibleFacts.forEach { fact ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = fact.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(0.42f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = fact.value,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(0.58f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Personality Dimensions & Working Hypotheses
            item {
                InnerverseSectionHeader(
                    eyebrow = "Interpretive Layer",
                    title = "Personality Dimensions",
                    trailing = {
                        CosmicPillBadge("${state.hypotheses.size}/7 hypotheses", tone = BadgeTone.CELESTIAL)
                    }
                )
            }

            item {
                CosmicGlassCard(modifier = Modifier.testTag("profile_dimensions_card")) {
                    Text(
                        text = "Hypotheses are synthesized strictly from your Discover reflections with evidence and uncertainty notes—never promoted to established facts automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        state.dimensionSummaries.forEachIndexed { idx, summary ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = summary.dimension.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${summary.responseCount} resp.",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ext.highContrastCelestialText
                                    )
                                }
                                if (summary.hypothesis != null) {
                                    val hyp = summary.hypothesis
                                    SpectrumBar(
                                        score = hyp.spectrumScore,
                                        lowLabel = summary.dimension.lowPole,
                                        highLabel = summary.dimension.highPole
                                    )
                                    Text(
                                        text = hyp.interpretation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${hyp.supportingEvidence} · ${hyp.uncertaintyNote}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.goldText
                                    )
                                } else {
                                    Text(
                                        text = "Unexplored dimension — visit Discover to add reflections.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (idx < state.dimensionSummaries.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            }
                        }
                    }
                }
            }

            // 3. Dedicated Memory Manager Launch Card + Stored Memories Summary
            item {
                InnerverseSectionHeader(
                    eyebrow = "Transparent Memory Vault",
                    title = "Memory Manager (${state.memories.size})",
                    trailing = {
                        OutlinedButton(
                            onClick = { showAddMemoryDialog = true },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("profile_add_memory_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add")
                        }
                    }
                )
            }

            item {
                CosmicGlassCard(
                    accentBorder = state.pendingMemoriesCount > 0,
                    modifier = Modifier.testTag("profile_memory_manager_card")
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CosmicPillBadge(
                            text = "${state.pendingMemoriesCount} pending review",
                            tone = if (state.pendingMemoriesCount > 0) BadgeTone.GOLD else BadgeTone.NEUTRAL
                        )
                        CosmicPillBadge(
                            text = "${state.confirmedMemoriesCount} confirmed",
                            tone = BadgeTone.VIOLET
                        )
                        CosmicPillBadge(
                            text = "${state.hypotheses.size} AI hypotheses",
                            tone = BadgeTone.CELESTIAL
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (state.pendingMemoriesCount > 0) {
                            "You have ${state.pendingMemoriesCount} unconfirmed candidate ${if (state.pendingMemoriesCount == 1) "memory" else "memories"} waiting for approval. Open Memory Manager to confirm, edit, reject, or inspect AI hypothesis evidence."
                        } else {
                            "Inspect, confirm, edit, or delete individual memories, adjust per-memory privacy, and review supporting evidence behind each AI hypothesis."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onOpenMemoryManager,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.violetFill,
                            contentColor = Color(0xFFF5F3FF)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_open_memory_manager_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ManageSearch,
                            contentDescription = stringResource(R.string.cd_memory_manager),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Memory Manager")
                    }
                }
            }

            if (state.memories.isEmpty()) {
                item {
                    CosmicGlassCard(modifier = Modifier.testTag("profile_empty_memories_card")) {
                        Text(
                            text = "No memories stored yet. Save insights from Companion messages, complete onboarding goals, or add a personal note above.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(state.memories, key = { it.id }) { mem ->
                    CosmicGlassCard(
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.testTag("profile_memory_card_${mem.id}")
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
                                CosmicPillBadge(mem.category, tone = BadgeTone.VIOLET)
                                CosmicPillBadge(mem.source.displayName, tone = BadgeTone.CELESTIAL)
                                CosmicPillBadge(mem.confidenceLabel.displayName, tone = BadgeTone.GOLD)
                            }
                            IconButton(
                                onClick = { onDeleteMemory(mem.id) },
                                modifier = Modifier.testTag("profile_delete_memory_${mem.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_delete_memory),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = mem.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Evidence: ${mem.evidence}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Updated ${dateFormatter.format(Instant.ofEpochMilli(mem.updatedAt))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clickable { onToggleMemoryConfirmed(mem) }
                                    .padding(vertical = 4.dp)
                                    .testTag("profile_confirm_memory_${mem.id}")
                            ) {
                                Icon(
                                    imageVector = if (mem.isConfirmed) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                    contentDescription = stringResource(R.string.cd_confirm_memory),
                                    tint = if (mem.isConfirmed) ext.goldText else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (mem.isConfirmed) "Confirmed" else "Unconfirmed",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (mem.isConfirmed) ext.goldText else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clickable { onCycleMemoryPrivacy(mem) }
                                    .padding(vertical = 4.dp)
                                    .testTag("profile_privacy_memory_${mem.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = ext.highContrastCelestialText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = mem.privacyLevel.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.highContrastCelestialText
                                )
                            }
                        }
                    }
                }
            }

            // 4. Theme, Privacy, Demo Profile & Data Controls
            item {
                InnerverseSectionHeader(
                    eyebrow = "Sanctuary Controls",
                    title = "Theme, Privacy & Data"
                )
            }

            item {
                CosmicGlassCard(modifier = Modifier.testTag("profile_settings_card")) {
                    Text(
                        text = "Appearance",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = state.preferences.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(mode.displayName) },
                                modifier = Modifier.testTag("profile_theme_${mode.name}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = ext.goldText,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "AI Companion & Discovery Engine",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AiEngineMode.entries.forEach { mode ->
                            FilterChip(
                                selected = state.preferences.aiEngineMode == mode,
                                onClick = { onSetAiEngineMode(mode) },
                                label = { Text(mode.displayName) },
                                modifier = Modifier.testTag("profile_ai_engine_${mode.name}")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = state.preferences.aiEngineMode.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    Spacer(modifier = Modifier.height(12.dp))

                    SettingsToggleRow(
                        title = "Companion selective context",
                        subtitle = "Allow MemoryRetriever to pass only the most relevant facts, confirmed memories, and hypotheses per turn.",
                        checked = state.preferences.companionContextEnabled,
                        onCheckedChange = onSetCompanionContextEnabled,
                        testTag = "profile_toggle_companion_context"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    SettingsToggleRow(
                        title = "Symbolic Cosmos context",
                        subtitle = "Allow Companion to reference your symbolic Sun sign when asked.",
                        checked = state.preferences.symbolicCosmosEnabled,
                        onCheckedChange = onSetSymbolicCosmosEnabled,
                        testTag = "profile_toggle_symbolic_cosmos"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    SettingsToggleRow(
                        title = "Load Demo Profile",
                        subtitle = "Explicitly populate a sample local profile (Lyra) to test all screens immediately. Off by default.",
                        checked = state.preferences.demoProfileLoaded,
                        onCheckedChange = onToggleDemoProfile,
                        testTag = "profile_toggle_demo_profile"
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRequestJsonExport,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_export_json_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Code,
                                contentDescription = stringResource(R.string.cd_export_json),
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export JSON")
                        }

                        OutlinedButton(
                            onClick = { showResetConfirmDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_reset_data_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.RestartAlt,
                                contentDescription = stringResource(R.string.cd_reset_data),
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reset Data")
                        }
                    }
                }
            }

            // 5. Optional Cloud Account & Firestore Sync Card
            item {
                InnerverseSectionHeader(
                    eyebrow = "Optional Cloud Backup",
                    title = "Account & Cloud Sync",
                    trailing = {
                        CosmicPillBadge(
                            text = if (state.authUser != null) "Signed In" else "Local Only",
                            tone = if (state.authUser != null) BadgeTone.GOLD else BadgeTone.NEUTRAL
                        )
                    }
                )
            }

            item {
                CosmicGlassCard(
                    accentBorder = state.authUser != null,
                    modifier = Modifier.testTag("profile_cloud_sync_card")
                ) {
                    val user = state.authUser
                    if (user == null) {
                        Text(
                            text = "Local-only mode is active — no sign-in is required to use Innerverse.",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Sign in optionally with Google (via Jetpack Credential Manager) to back up your profile facts, Discover responses, working hypotheses, and confirmed non-private memories to Cloud Firestore.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        state.authErrorMessage?.let { err ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { onSignInWithGoogle(context) },
                            enabled = !state.isAuthBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ext.violetFill,
                                contentColor = Color(0xFFF5F3FF)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_google_signin_button")
                        ) {
                            if (state.isAuthBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color(0xFFF5F3FF)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Signing in...")
                            } else {
                                Icon(Icons.Outlined.CloudSync, contentDescription = stringResource(R.string.cd_cloud_sync), modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Sign in with Google (Optional)")
                            }
                        }
                    } else {
                        Text(
                            text = user.displayName ?: "Google Account Connected",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        user.email?.let { email ->
                            Text(
                                text = email,
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.highContrastCelestialText
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        SettingsToggleRow(
                            title = "Auto-sync confirmed data to Firestore",
                            subtitle = "Private ('Device Only') and unconfirmed candidate memories are never uploaded.",
                            checked = state.preferences.cloudSyncEnabled,
                            onCheckedChange = onSetCloudSyncEnabled,
                            testTag = "profile_toggle_cloud_sync"
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        val isSyncing = state.cloudSyncState.status == CloudSyncStatus.SYNCING
                        Text(
                            text = state.cloudSyncState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.cloudSyncState.status == CloudSyncStatus.ERROR) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        state.preferences.lastSyncTimestamp?.let { ts ->
                            Text(
                                text = "Last synced: ${dateFormatter.format(Instant.ofEpochMilli(ts))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.goldText
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onSyncNow,
                                enabled = !isSyncing,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ext.violetFill,
                                    contentColor = Color(0xFFF5F3FF)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("profile_sync_now_button")
                            ) {
                                if (isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = Color(0xFFF5F3FF)
                                    )
                                } else {
                                    Icon(Icons.Outlined.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sync Now")
                            }
                            OutlinedButton(
                                onClick = onPullFromCloud,
                                enabled = !isSyncing,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("profile_pull_cloud_button")
                            ) {
                                Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pull Backup")
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(
                            onClick = { onSignOut(context) },
                            enabled = !state.isAuthBusy,
                            modifier = Modifier.testTag("profile_sign_out_button")
                        ) {
                            Text("Sign out & return to local-only mode")
                        }
                    }
                }
            }

            // 6. Architecture Status Card
            item {
                CosmicGlassCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        text = "ARCHITECTURE STATUS · v0.1.0-alpha (Phase 03)",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.goldText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "AI Provider: ${state.aiProviderName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Cloud Sync: ${state.cloudStatusNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Identity: ${state.authStatusNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    // Edit Facts Dialog
    if (showEditFactsDialog) {
        EditFactsDialog(
            initialForm = state.toOnboardingFormData(),
            onDismiss = { showEditFactsDialog = false },
            onSave = { updated ->
                onUpdateFacts(updated)
                showEditFactsDialog = false
            }
        )
    }

    // Add Manual Memory Dialog
    if (showAddMemoryDialog) {
        AddManualMemoryDialog(
            onDismiss = { showAddMemoryDialog = false },
            onAdd = { cat, content, privacy ->
                onAddManualMemory(cat, content, privacy)
                showAddMemoryDialog = false
            }
        )
    }

    // JSON Export Preview & Share Dialog
    state.exportedJsonPreview?.let { json ->
        AlertDialog(
            onDismissRequest = onDismissJsonExport,
            title = { Text("Local Data Export (JSON)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Complete snapshot of your local Room database (facts, responses, hypotheses, memories, and chat).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = json,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_SUBJECT, "Innerverse Local Data Export")
                            putExtra(Intent.EXTRA_TEXT, json)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Export Innerverse JSON"))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.violetFill, contentColor = Color(0xFFF5F3FF))
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clip.setPrimaryClip(ClipData.newPlainText("Innerverse JSON", json))
                        }
                    ) {
                        Text("Copy")
                    }
                    TextButton(onClick = onDismissJsonExport) {
                        Text("Close")
                    }
                }
            }
        )
    }

    // Full Local Data Reset Confirmation
    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = { Text("Reset all local data?") },
            text = {
                Text("This permanently deletes all stored User Facts, Discover responses, Hypotheses, Memories, and Companion history from this device.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirmDialog = false
                        onResetAllData(true)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Wipe & Restart")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            showResetConfirmDialog = false
                            onResetAllData(false)
                        }
                    ) {
                        Text("Wipe Only")
                    }
                    TextButton(onClick = { showResetConfirmDialog = false }) {
                        Text("Cancel")
                    }
                }
            }
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun EditFactsDialog(
    initialForm: OnboardingFormData,
    onDismiss: () -> Unit,
    onSave: (OnboardingFormData) -> Unit
) {
    val context = LocalContext.current
    val ext = LocalInnerverseColors.current
    var name by remember { mutableStateOf(initialForm.preferredName) }
    var pronouns by remember { mutableStateOf(initialForm.pronouns) }
    var birthDate by remember { mutableStateOf(initialForm.birthDateIso) }
    var birthTime by remember { mutableStateOf(initialForm.birthTimeIso) }
    var birthTimeUnknown by remember { mutableStateOf(initialForm.birthTimeUnknown) }
    var birthPlace by remember { mutableStateOf(initialForm.birthPlace) }
    var interests by remember { mutableStateOf(initialForm.interests) }
    var goals by remember { mutableStateOf(initialForm.explorationGoals) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Profile Facts") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Preferred name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pronouns,
                    onValueChange = { pronouns = it },
                    label = { Text("Pronouns") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        val initDate = runCatching { LocalDate.parse(birthDate) }
                            .getOrDefault(LocalDate.of(1995, 6, 15))
                        DatePickerDialog(
                            context,
                            { _, y, m, d -> birthDate = String.format("%04d-%02d-%02d", y, m + 1, d) },
                            initDate.year,
                            initDate.monthValue - 1,
                            initDate.dayOfMonth
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (birthDate.isBlank()) "Pick Date of Birth" else "Birth Date: $birthDate")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Birth time unknown", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = birthTimeUnknown, onCheckedChange = { birthTimeUnknown = it })
                }
                if (!birthTimeUnknown) {
                    OutlinedButton(
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, h, min -> birthTime = String.format("%02d:%02d", h, min) },
                                12,
                                0,
                                true
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (birthTime.isBlank()) "Pick Birth Time" else "Birth Time: $birthTime")
                    }
                }
                OutlinedTextField(
                    value = birthPlace,
                    onValueChange = { birthPlace = it },
                    label = { Text("Birthplace") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = interests,
                    onValueChange = { interests = it },
                    label = { Text("Interests") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = goals,
                    onValueChange = { goals = it },
                    label = { Text("Exploration goals") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        OnboardingFormData(
                            preferredName = name,
                            birthDateIso = birthDate,
                            birthTimeIso = if (birthTimeUnknown) "" else birthTime,
                            birthTimeUnknown = birthTimeUnknown,
                            birthPlace = birthPlace,
                            pronouns = pronouns,
                            interests = interests,
                            explorationGoals = goals
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ext.violetFill, contentColor = Color(0xFFF5F3FF))
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddManualMemoryDialog(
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
