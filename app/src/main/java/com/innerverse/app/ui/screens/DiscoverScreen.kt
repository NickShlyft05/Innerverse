package com.innerverse.app.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.innerverse.app.domain.model.DiscoveryDimension
import com.innerverse.app.domain.model.DiscoveryQuestion
import com.innerverse.app.domain.model.QuestionType
import com.innerverse.app.ui.InnerverseUiState
import com.innerverse.app.ui.components.BadgeTone
import com.innerverse.app.ui.components.CosmicGlassCard
import com.innerverse.app.ui.components.CosmicPillBadge
import com.innerverse.app.ui.components.InnerverseSectionHeader
import com.innerverse.app.ui.components.SpectrumBar
import com.innerverse.app.ui.theme.EditorialSerifFamily
import com.innerverse.app.ui.theme.LocalInnerverseColors

@Composable
fun DiscoverScreen(
    state: InnerverseUiState,
    onSubmitAnswer: (DiscoveryQuestion, String, Float?) -> Unit,
    onSkipQuestion: (String) -> Unit,
    onSelectDimensionFocus: (DiscoveryDimension?) -> Unit,
    onActivateSuggestedFollowUp: () -> Unit,
    onDismissSuggestedFollowUp: () -> Unit,
    onSwitchToOfflineEngine: () -> Unit,
    onDismissAiError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalInnerverseColors.current
    val selection = state.currentSelection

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
            item {
                InnerverseSectionHeader(
                    eyebrow = "Adaptive Inquiry",
                    title = "Discover",
                    trailing = {
                        selection?.let {
                            CosmicPillBadge(
                                text = "${it.totalAnsweredUnique}/${it.totalBankSize} mapped",
                                tone = BadgeTone.GOLD
                            )
                        }
                    }
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Questions adapt dynamically to prioritize the dimensions with the fewest reflections.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Dimension focus selector row
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("discover_dimension_filters")
                ) {
                    item {
                        FilterChip(
                            selected = state.preferredDiscoveryDimension == null,
                            onClick = { onSelectDimensionFocus(null) },
                            label = { Text("Auto-Adaptive") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ext.violetFill.copy(alpha = 0.28f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.testTag("discover_filter_auto")
                        )
                    }
                    items(state.dimensionSummaries) { summary ->
                        FilterChip(
                            selected = state.preferredDiscoveryDimension == summary.dimension,
                            onClick = {
                                val next = if (state.preferredDiscoveryDimension == summary.dimension) null else summary.dimension
                                onSelectDimensionFocus(next)
                            },
                            label = { Text("${summary.dimension.shortLabel} (${summary.responseCount})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ext.celestialAccent.copy(alpha = 0.28f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.testTag("discover_filter_${summary.dimension.name}")
                        )
                    }
                }
            }

            // Gemini analysis progress or transparent error notice
            if (state.isAnalyzingDiscovery) {
                item {
                    CosmicGlassCard(contentPadding = PaddingValues(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = ext.highContrastVioletText
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Gemini is synthesizing supporting evidence & a follow-up question...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            state.aiErrorMessage?.let { err ->
                item {
                    CosmicGlassCard(
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.testTag("discover_ai_error_card")
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onSwitchToOfflineEngine) {
                                Text("Use Offline Engine")
                            }
                            TextButton(onClick = onDismissAiError) {
                                Text("Dismiss")
                            }
                        }
                    }
                }
            }

            // Gemini-proposed Follow-Up Question targeting under-explored dimensions
            val followUp = state.suggestedFollowUp
            if (followUp != null && !state.usingSuggestedFollowUp) {
                item {
                    CosmicGlassCard(
                        accentBorder = true,
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier.testTag("discover_suggested_followup_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CosmicPillBadge("Gemini Follow-Up · ${followUp.question.dimension.shortLabel}", tone = BadgeTone.GOLD)
                            TextButton(onClick = onDismissSuggestedFollowUp) { Text("Dismiss") }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = followUp.question.prompt,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = followUp.rationale,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onActivateSuggestedFollowUp,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ext.violetFill,
                                contentColor = Color(0xFFF5F3FF)
                            ),
                            modifier = Modifier.testTag("discover_accept_followup_button")
                        ) {
                            Text("Explore This Follow-Up")
                        }
                    }
                }
            }

            // Active Adaptive Question Card
            if (selection != null) {
                item {
                    AnimatedContent(
                        targetState = selection.question,
                        label = "adaptive_question_transition"
                    ) { question ->
                        ActiveQuestionCard(
                            question = question,
                            selectionReason = selection.selectionReason,
                            onSubmit = { answer, score -> onSubmitAnswer(question, answer, score) },
                            onSkip = { onSkipQuestion(question.id) }
                        )
                    }
                }
            }

            // Dimension Balance Map
            item {
                Spacer(modifier = Modifier.height(4.dp))
                InnerverseSectionHeader(
                    eyebrow = "7-Dimension Balance",
                    title = "Exploration Coverage"
                )
            }

            items(state.dimensionSummaries, key = { it.dimension.name }) { summary ->
                CosmicGlassCard(
                    modifier = Modifier
                        .clickable { onSelectDimensionFocus(summary.dimension) }
                        .testTag("discover_dimension_card_${summary.dimension.name}"),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = summary.dimension.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = summary.dimension.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        CosmicPillBadge(
                            text = "${summary.responseCount} ${if (summary.responseCount == 1) "entry" else "entries"}",
                            tone = if (summary.responseCount == 0) BadgeTone.NEUTRAL else BadgeTone.CELESTIAL
                        )
                    }

                    summary.hypothesis?.let { hyp ->
                        Spacer(modifier = Modifier.height(10.dp))
                        SpectrumBar(
                            score = hyp.spectrumScore,
                            lowLabel = summary.dimension.lowPole,
                            highLabel = summary.dimension.highPole
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${hyp.title} · ${hyp.confidenceLabel.displayName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.goldText
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ActiveQuestionCard(
    question: DiscoveryQuestion,
    selectionReason: String,
    onSubmit: (String, Float?) -> Unit,
    onSkip: () -> Unit
) {
    val ext = LocalInnerverseColors.current
    var selectedOptionIndex by remember(question.id) { mutableIntStateOf(-1) }
    var ratingValue by remember(question.id) { mutableIntStateOf(3) }
    var freeText by remember(question.id) { mutableStateOf("") }

    val canSubmit = when (question.type) {
        QuestionType.MULTIPLE_CHOICE, QuestionType.SCENARIO -> selectedOptionIndex in question.options.indices
        QuestionType.RATING_SCALE -> ratingValue in 1..5
        QuestionType.FREE_TEXT -> freeText.trim().length >= 3
    }

    CosmicGlassCard(
        accentBorder = true,
        modifier = Modifier.testTag("discover_active_question_card")
    ) {
        // Adaptive selection transparency banner
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = ext.goldText,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = selectionReason,
                style = MaterialTheme.typography.labelMedium,
                color = ext.goldText
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CosmicPillBadge(question.dimension.shortLabel, tone = BadgeTone.VIOLET)
            CosmicPillBadge(question.type.badge, tone = BadgeTone.CELESTIAL)
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = question.prompt,
            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = EditorialSerifFamily),
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(18.dp))

        when (question.type) {
            QuestionType.MULTIPLE_CHOICE, QuestionType.SCENARIO -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    question.options.forEachIndexed { idx, opt ->
                        val selected = selectedOptionIndex == idx
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { selectedOptionIndex = idx }
                                .testTag("discover_option_$idx"),
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) {
                                ext.violetFill.copy(alpha = if (ext.isDark) 0.26f else 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            },
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) ext.electricAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = opt.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = opt.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (selected) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = ext.highContrastVioletText
                                    )
                                }
                            }
                        }
                    }
                }
            }

            QuestionType.RATING_SCALE -> {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        (1..5).forEach { value ->
                            val selected = ratingValue == value
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) ext.violetFill
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) ext.goldAccent else MaterialTheme.colorScheme.outline,
                                        shape = CircleShape
                                    )
                                    .clickable { ratingValue = value }
                                    .testTag("discover_rating_$value"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$value",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) Color(0xFFF5F3FF) else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "1 · ${question.scaleMinLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "5 · ${question.scaleMaxLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            QuestionType.FREE_TEXT -> {
                OutlinedTextField(
                    value = freeText,
                    onValueChange = { freeText = it },
                    label = { Text("Your honest reflection") },
                    placeholder = { Text("Write a sentence or two—stored locally on-device...") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("discover_free_text_input")
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onSkip,
                modifier = Modifier.testTag("discover_skip_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.SkipNext,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Skip")
            }

            Button(
                onClick = {
                    when (question.type) {
                        QuestionType.MULTIPLE_CHOICE, QuestionType.SCENARIO -> {
                            val opt = question.options[selectedOptionIndex]
                            onSubmit("${opt.label} — ${opt.detail}", opt.scoreWeight)
                        }
                        QuestionType.RATING_SCALE -> {
                            val score = (ratingValue - 1) / 4f
                            val descriptor = when (ratingValue) {
                                1 -> question.scaleMinLabel
                                5 -> question.scaleMaxLabel
                                else -> "Mid-spectrum ($ratingValue/5)"
                            }
                            onSubmit("$ratingValue / 5 — $descriptor", score)
                        }
                        QuestionType.FREE_TEXT -> {
                            onSubmit(freeText.trim(), null)
                        }
                    }
                },
                enabled = canSubmit,
                modifier = Modifier
                    .weight(1f)
                    .testTag("discover_submit_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ext.violetFill,
                    contentColor = Color(0xFFF5F3FF)
                )
            ) {
                Text("Record Reflection")
            }
        }
    }
}
