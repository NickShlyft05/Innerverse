package com.innerverse.app.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.innerverse.app.R
import com.innerverse.app.domain.usecase.AdaptiveDiscoveryEngine
import com.innerverse.app.ui.InnerverseUiState
import com.innerverse.app.ui.components.BadgeTone
import com.innerverse.app.ui.components.CosmicGlassCard
import com.innerverse.app.ui.components.CosmicPillBadge
import com.innerverse.app.ui.components.InnerverseSectionHeader
import com.innerverse.app.ui.components.OrbitalProgressRing
import com.innerverse.app.ui.components.SpectrumBar
import com.innerverse.app.ui.theme.EditorialSerifFamily
import com.innerverse.app.ui.theme.LocalInnerverseColors
import java.time.LocalTime

@Composable
fun HomeScreen(
    state: InnerverseUiState,
    onNavigateToDiscover: () -> Unit,
    onNavigateToCompanion: (String?) -> Unit,
    onNavigateToCosmos: () -> Unit,
    onNavigateToProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalInnerverseColors.current
    val timeGreeting = when (LocalTime.now().hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..21 -> "Good evening"
        else -> "Under quiet stars"
    }
    val greetingTitle = state.preferredName?.let { "$timeGreeting, $it" } ?: "$timeGreeting, Explorer"
    val uniqueAnswered = state.responses.map { it.questionId }.distinct().size
    val totalBank = AdaptiveDiscoveryEngine.questionBank.size

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Hero Observatory Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(192.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .border(
                            1.dp,
                            Brush.linearGradient(
                                listOf(
                                    ext.goldAccent.copy(alpha = 0.45f),
                                    ext.electricAccent.copy(alpha = 0.3f)
                                )
                            ),
                            RoundedCornerShape(26.dp)
                        )
                        .testTag("home_hero_banner")
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_cosmic_nebula_1796599478282),
                        contentDescription = stringResource(R.string.cd_cosmic_backdrop),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x33080810),
                                        Color(0xD9080810)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(20.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CosmicPillBadge("INNERVERSE", tone = BadgeTone.GOLD)
                            if (state.preferences.demoProfileLoaded) {
                                CosmicPillBadge("Demo Profile", tone = BadgeTone.CELESTIAL)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = greetingTitle,
                            style = MaterialTheme.typography.displayMedium,
                            color = Color(0xFFF5F3FF)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "On-device observatory · ${state.memories.size} memories stored locally",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFC4B5FD)
                        )
                    }
                }
            }

            // Discovery Progress Card
            item {
                CosmicGlassCard(
                    accentBorder = true,
                    modifier = Modifier.testTag("home_discovery_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OrbitalProgressRing(
                            progress = state.discoveryCompletionFraction,
                            centerPrimary = "${state.answeredDimensionsCount}/7",
                            centerSecondary = "Dimensions",
                            size = 104.dp
                        )
                        Spacer(modifier = Modifier.width(18.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "DISCOVERY ORBIT",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.goldText
                            )
                            Text(
                                text = if (uniqueAnswered == 0) {
                                    "Your inner sky is open"
                                } else {
                                    "$uniqueAnswered of $totalBank reflections logged"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = state.currentSelection?.selectionReason
                                    ?: "Adaptive prompts prioritize your least-explored dimensions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = onNavigateToDiscover,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_open_discover_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.violetFill,
                            contentColor = Color(0xFFF5F3FF)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Explore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (uniqueAnswered == 0) "Begin Adaptive Discovery" else "Continue Discovery")
                    }
                }
            }

            // Daily Reflective Prompt
            state.dailyPrompt?.let { prompt ->
                item {
                    InnerverseSectionHeader(
                        eyebrow = "Daily Inquiry",
                        title = prompt.title,
                        trailing = {
                            CosmicPillBadge(prompt.focusTag, tone = BadgeTone.GOLD)
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    CosmicGlassCard(
                        goldHighlight = true,
                        modifier = Modifier.testTag("home_daily_prompt_card")
                    ) {
                        Text(
                            text = "“${prompt.prompt}”",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = EditorialSerifFamily,
                                fontStyle = FontStyle.Italic
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedButton(
                            onClick = { onNavigateToCompanion("Reflecting on today's prompt: ${prompt.prompt}") },
                            modifier = Modifier.testTag("home_reflect_prompt_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = null,
                                tint = ext.highContrastVioletText,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Explore with Companion",
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Emerging Traits / Hypotheses Summary
            item {
                InnerverseSectionHeader(
                    eyebrow = "Working Hypotheses",
                    title = "Emerging Traits",
                    trailing = {
                        CosmicPillBadge("Tentative · Never Auto-Fact", tone = BadgeTone.NEUTRAL)
                    }
                )
            }

            if (state.hypotheses.isEmpty()) {
                item {
                    CosmicGlassCard(modifier = Modifier.testTag("home_empty_traits_card")) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = ext.highContrastCelestialText,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "No hypotheses synthesized yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Innerverse never invents traits before you share reflections. Answer prompts in Discover to watch tentative hypotheses take shape with clear evidence.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                items(state.hypotheses.take(3).size) { idx ->
                    val hyp = state.hypotheses[idx]
                    CosmicGlassCard(
                        modifier = Modifier.testTag("home_hypothesis_card_${hyp.dimension.name}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = hyp.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            CosmicPillBadge("${hyp.responseCount} signal${if (hyp.responseCount == 1) "" else "s"}", tone = BadgeTone.CELESTIAL)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = hyp.interpretation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SpectrumBar(
                            score = hyp.spectrumScore,
                            lowLabel = hyp.dimension.lowPole,
                            highLabel = hyp.dimension.highPole
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = hyp.uncertaintyNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.goldText
                        )
                    }
                }
            }

            // Quick Links Row: Cosmos & Local Memory Vault
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CosmicGlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigateToCosmos() }
                            .testTag("home_cosmos_shortcut"),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NightsStay,
                            contentDescription = null,
                            tint = ext.goldText,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = state.astrologyProfile?.let { "${it.sunSign.glyph} ${it.sunSign.displayName}" } ?: "Cosmos",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = state.astrologyProfile?.let { "${it.sunSign.element.displayName} · Symbolic" } ?: "Add birth date",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    CosmicGlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigateToProfile() }
                            .testTag("home_profile_shortcut"),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Memory,
                            contentDescription = null,
                            tint = ext.highContrastVioletText,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "${state.memories.size} Memories",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Inspect & Export",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = ext.highContrastVioletText,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
