package com.innerverse.app.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Verified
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.innerverse.app.R
import com.innerverse.app.astrology.AstrologyEngine
import com.innerverse.app.astrology.CalculationPrecision
import com.innerverse.app.ui.InnerverseUiState
import com.innerverse.app.ui.OnboardingFormData
import com.innerverse.app.ui.components.BadgeTone
import com.innerverse.app.ui.components.CosmicGlassCard
import com.innerverse.app.ui.components.CosmicPillBadge
import com.innerverse.app.ui.components.InnerverseSectionHeader
import com.innerverse.app.ui.theme.EditorialSerifFamily
import com.innerverse.app.ui.theme.LocalInnerverseColors
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CosmosScreen(
    state: InnerverseUiState,
    onUpdateBirthDate: (OnboardingFormData) -> Unit,
    onReflectInCompanion: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalInnerverseColors.current
    val context = LocalContext.current
    val astro = state.astrologyProfile

    fun openBirthDatePicker() {
        val form = state.toOnboardingFormData()
        val initial = runCatching { LocalDate.parse(form.birthDateIso) }
            .getOrDefault(LocalDate.of(1995, 6, 15))
        DatePickerDialog(
            context,
            { _, y, m, d ->
                val iso = String.format("%04d-%02d-%02d", y, m + 1, d)
                onUpdateBirthDate(form.copy(birthDateIso = iso))
            },
            initial.year,
            initial.monthValue - 1,
            initial.dayOfMonth
        ).show()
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
            item {
                InnerverseSectionHeader(
                    eyebrow = "Western Tropical Engine",
                    title = "Cosmos",
                    trailing = {
                        CosmicPillBadge("Symbolic Lens", tone = BadgeTone.GOLD)
                    }
                )
            }

            // Explicit Symbolic Disclaimer (always visible, separated from science)
            item {
                CosmicGlassCard(
                    goldHighlight = true,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.testTag("cosmos_disclaimer_card")
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = ext.goldText,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Symbolic Reflection, Not Science",
                                style = MaterialTheme.typography.titleSmall,
                                color = ext.goldText
                            )
                            Text(
                                text = AstrologyEngine.SYMBOLIC_DISCLAIMER,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (astro == null) {
                item {
                    CosmicGlassCard(
                        accentBorder = true,
                        modifier = Modifier.testTag("cosmos_empty_state_card")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_celestial_orb_1796599480538),
                                contentDescription = stringResource(R.string.cd_celestial_orb),
                                modifier = Modifier
                                    .size(164.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, ext.goldAccent.copy(alpha = 0.45f), CircleShape),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Add a Birth Date to Map Your Solar Position",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Calculated entirely on-device by the independent astrology module. Birth time is optional for the Sun sign.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { openBirthDatePicker() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ext.violetFill,
                                    contentColor = Color(0xFFF5F3FF)
                                ),
                                modifier = Modifier.testTag("cosmos_add_birthdate_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarMonth,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Select Date of Birth")
                            }
                        }
                    }
                }
            } else {
                // Sun Sign Hero Card
                item {
                    CosmicGlassCard(
                        accentBorder = true,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.testTag("cosmos_sun_sign_card")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_celestial_orb_1796599480538),
                                contentDescription = stringResource(R.string.cd_celestial_orb),
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0x44080810), Color(0xEA080810))
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(20.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CosmicPillBadge(
                                        text = astro.precision.label,
                                        tone = if (astro.precision.isVerified) BadgeTone.CELESTIAL else BadgeTone.GOLD
                                    )
                                    CosmicPillBadge(
                                        text = String.format("☉ %.1f°", astro.degreeInSign),
                                        tone = BadgeTone.NEUTRAL
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "${astro.sunSign.glyph}  ${astro.sunSign.displayName}",
                                    style = MaterialTheme.typography.displayMedium.copy(fontSize = 36.sp),
                                    color = Color(0xFFF5F3FF)
                                )
                                Text(
                                    text = "${astro.sunSign.symbolicArchetype} · ${astro.sunSign.dateRangeLabel}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFC4B5FD)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (astro.precision == CalculationPrecision.VERIFIED_SOLAR_INTERIOR) {
                                        Icons.Outlined.Verified
                                    } else {
                                        Icons.Outlined.Info
                                    },
                                    contentDescription = null,
                                    tint = if (astro.precision.isVerified) ext.highContrastCelestialText else ext.goldText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = astro.precisionExplanation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Text(
                                text = astro.sunSign.reflectionSummary,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                astro.sunSign.keywords.forEach { kw ->
                                    CosmicPillBadge(kw, tone = BadgeTone.VIOLET)
                                }
                            }
                        }
                    }
                }

                // Element & Modality Breakdown
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CosmicGlassCard(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Text(
                                text = "ELEMENT",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.goldText
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = astro.sunSign.element.displayName,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = astro.sunSign.element.symbolicTheme,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = astro.sunSign.element.reflectiveLens,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        CosmicGlassCard(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Text(
                                text = "MODALITY",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.highContrastCelestialText
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = astro.sunSign.modality.displayName,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = astro.sunSign.modality.symbolicRole,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = astro.sunSign.modality.reflectiveLens,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Symbolic Reflection Prompt
                item {
                    CosmicGlassCard(goldHighlight = true) {
                        Text(
                            text = "SYMBOLIC INQUIRY",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.goldText
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "“${astro.sunSign.inquiryPrompt}”",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = EditorialSerifFamily,
                                fontStyle = FontStyle.Italic
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = {
                                    onReflectInCompanion("Reflecting on my symbolic ${astro.sunSign.displayName} prompt: ${astro.sunSign.inquiryPrompt}")
                                },
                                modifier = Modifier.testTag("cosmos_reflect_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Discuss in Companion")
                            }
                            OutlinedButton(
                                onClick = { openBirthDatePicker() },
                                modifier = Modifier.testTag("cosmos_change_birthdate_button")
                            ) {
                                Text("Change Date")
                            }
                        }
                    }
                }

                // Extensible Planetary Architecture (Moon / Rising / Planets)
                item {
                    InnerverseSectionHeader(
                        eyebrow = "Extensible Chart Architecture",
                        title = "Upcoming Placements"
                    )
                }

                items(astro.upcomingPlacements, key = { it.body.name }) { placement ->
                    CosmicGlassCard(contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${placement.body.glyph}  ${placement.body.displayName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            CosmicPillBadge(placement.precision.label, tone = BadgeTone.NEUTRAL)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = placement.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
