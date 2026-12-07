package com.innerverse.app.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.innerverse.app.R
import com.innerverse.app.ui.OnboardingFormData
import com.innerverse.app.ui.components.BadgeTone
import com.innerverse.app.ui.components.CosmicGlassCard
import com.innerverse.app.ui.components.CosmicPillBadge
import com.innerverse.app.ui.theme.LocalInnerverseColors
import kotlinx.coroutines.delay
import java.time.LocalDate

@Composable
fun SplashScreen(
    onFinished: () -> Unit
) {
    val ext = LocalInnerverseColors.current
    var visible by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 650),
        label = "splash_alpha"
    )

    LaunchedEffect(Unit) {
        visible = true
        delay(1250L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable { onFinished() }
            .testTag("splash_screen")
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .alpha(alpha)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_innerverse_icon_1796599478379),
                contentDescription = stringResource(R.string.cd_app_emblem),
                modifier = Modifier
                    .size(112.dp)
                    .clip(CircleShape)
                    .border(1.dp, ext.goldAccent.copy(alpha = 0.55f), CircleShape),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "INNERVERSE",
                style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = 6.sp),
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        Text(
            text = "v0.1.0-alpha · Local Sanctuary",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialForm: OnboardingFormData,
    onComplete: (OnboardingFormData) -> Unit,
    onSkip: () -> Unit
) {
    val ext = LocalInnerverseColors.current
    val context = LocalContext.current

    var step by rememberSaveable { mutableIntStateOf(0) }
    var preferredName by rememberSaveable { mutableStateOf(initialForm.preferredName) }
    var pronouns by rememberSaveable { mutableStateOf(initialForm.pronouns) }
    var birthDateIso by rememberSaveable { mutableStateOf(initialForm.birthDateIso) }
    var birthTimeIso by rememberSaveable { mutableStateOf(initialForm.birthTimeIso) }
    var birthTimeUnknown by rememberSaveable { mutableStateOf(initialForm.birthTimeUnknown) }
    var birthPlace by rememberSaveable { mutableStateOf(initialForm.birthPlace) }
    var interests by rememberSaveable { mutableStateOf(initialForm.interests) }
    var explorationGoals by rememberSaveable { mutableStateOf(initialForm.explorationGoals) }

    val suggestedInterests = listOf(
        "Astronomy", "Philosophy", "Journaling", "Mindfulness", "Creativity", "Psychology", "Music", "Nature"
    )
    val suggestedGoals = listOf(
        "Understand decision patterns",
        "Hold uncertainty calmly",
        "Clarify creative direction",
        "Build gentle self-awareness"
    )

    fun buildForm() = OnboardingFormData(
        preferredName = preferredName,
        birthDateIso = birthDateIso,
        birthTimeIso = if (birthTimeUnknown) "" else birthTimeIso,
        birthTimeUnknown = birthTimeUnknown,
        birthPlace = birthPlace,
        pronouns = pronouns,
        interests = interests,
        explorationGoals = explorationGoals
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                // Top progress & Skip row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(3) { idx ->
                            val active = idx <= step
                            Box(
                                modifier = Modifier
                                    .width(if (idx == step) 28.dp else 12.dp)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) ext.electricAccent
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                    )
                            )
                        }
                    }

                    TextButton(
                        onClick = onSkip,
                        modifier = Modifier.testTag("onboarding_skip_button")
                    ) {
                        Text(
                            text = "Skip for now",
                            color = ext.highContrastVioletText
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                AnimatedContent(
                    targetState = step,
                    modifier = Modifier.weight(1f),
                    label = "onboarding_step"
                ) { currentStep ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        when (currentStep) {
                            0 -> {
                                // Step 1: Welcome & Local-first architecture notice
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .border(
                                            1.dp,
                                            ext.goldAccent.copy(alpha = 0.35f),
                                            RoundedCornerShape(24.dp)
                                        )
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
                                                    listOf(Color.Transparent, Color(0xCC080810))
                                                )
                                            )
                                    )
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(18.dp)
                                    ) {
                                        CosmicPillBadge("Local-First · Phase 03", tone = BadgeTone.GOLD)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "Welcome to Innerverse",
                                            style = MaterialTheme.typography.displayMedium,
                                            color = Color(0xFFF5F3FF)
                                        )
                                    }
                                }

                                Text(
                                    text = "A calm observatory for adaptive self-reflection, transparent memory, and symbolic contemplation.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                CosmicGlassCard(accentBorder = true) {
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(
                                            imageVector = Icons.Outlined.Lock,
                                            contentDescription = null,
                                            tint = ext.goldText,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = "Private on This Device",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = stringResource(R.string.local_first_notice),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                CosmicGlassCard {
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(
                                            imageVector = Icons.Outlined.AutoAwesome,
                                            contentDescription = null,
                                            tint = ext.highContrastVioletText,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = "Everything Here Is Optional",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Share as much or as little as feels comfortable. Every detail can be edited, exported as JSON, or wiped anytime in Profile.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            1 -> {
                                // Step 2: Optional Identity & Birth Coordinates
                                Text(
                                    text = "Identity & Coordinates",
                                    style = MaterialTheme.typography.displayMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "Optional details personalize your greetings and unlock the symbolic Western tropical Sun sign in Cosmos.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                CosmicGlassCard {
                                    OutlinedTextField(
                                        value = preferredName,
                                        onValueChange = { preferredName = it },
                                        label = { Text("Preferred name (optional)") },
                                        placeholder = { Text("How should Innerverse greet you?") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_name_input")
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    OutlinedTextField(
                                        value = pronouns,
                                        onValueChange = { pronouns = it },
                                        label = { Text("Pronouns (optional)") },
                                        placeholder = { Text("e.g., she/her, they/them, he/him") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_pronouns_input")
                                    )
                                }

                                CosmicGlassCard(accentBorder = true) {
                                    Text(
                                        text = "Birth Coordinates (Optional)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))

                                    OutlinedButton(
                                        onClick = {
                                            val initial = runCatching { LocalDate.parse(birthDateIso) }
                                                .getOrDefault(LocalDate.of(1995, 6, 15))
                                            DatePickerDialog(
                                                context,
                                                { _, y, m, d ->
                                                    birthDateIso = String.format("%04d-%02d-%02d", y, m + 1, d)
                                                },
                                                initial.year,
                                                initial.monthValue - 1,
                                                initial.dayOfMonth
                                            ).show()
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_birthdate_picker"),
                                        border = BorderStroke(1.dp, ext.electricAccent.copy(alpha = 0.45f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CalendarMonth,
                                            contentDescription = null,
                                            tint = ext.highContrastVioletText
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (birthDateIso.isBlank()) "Select Date of Birth" else "Date of Birth: $birthDateIso",
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Birth time unknown",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Sun sign works without birth time; exact time prepares future Moon/Rising slots.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Switch(
                                            checked = birthTimeUnknown,
                                            onCheckedChange = { birthTimeUnknown = it },
                                            modifier = Modifier.testTag("onboarding_birth_time_unknown_switch")
                                        )
                                    }

                                    if (!birthTimeUnknown) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        OutlinedButton(
                                            onClick = {
                                                TimePickerDialog(
                                                    context,
                                                    { _, h, min ->
                                                        birthTimeIso = String.format("%02d:%02d", h, min)
                                                    },
                                                    12,
                                                    0,
                                                    true
                                                ).show()
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("onboarding_birthtime_picker")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Schedule,
                                                contentDescription = null,
                                                tint = ext.highContrastCelestialText
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (birthTimeIso.isBlank()) "Pick Birth Time (24h)" else "Birth Time: $birthTimeIso",
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))
                                    OutlinedTextField(
                                        value = birthPlace,
                                        onValueChange = { birthPlace = it },
                                        label = { Text("Birthplace (optional)") },
                                        placeholder = { Text("City, region, or country") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_birthplace_input")
                                    )
                                }
                            }

                            else -> {
                                // Step 3: Interests & Exploration Goals
                                Text(
                                    text = "Curiosities & Focus",
                                    style = MaterialTheme.typography.displayMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "Give your local Companion gentle starting context about what draws your curiosity.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                CosmicGlassCard {
                                    Text(
                                        text = "Interests",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        suggestedInterests.forEach { topic ->
                                            val selected = interests.contains(topic, ignoreCase = true)
                                            FilterChip(
                                                selected = selected,
                                                onClick = {
                                                    val items = interests.split(",").map { it.trim() }.filter { it.isNotBlank() }.toMutableList()
                                                    if (selected) {
                                                        items.removeAll { it.equals(topic, ignoreCase = true) }
                                                    } else {
                                                        items.add(topic)
                                                    }
                                                    interests = items.joinToString(", ")
                                                },
                                                label = { Text(topic) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = ext.violetFill.copy(alpha = 0.28f),
                                                    selectedLabelColor = MaterialTheme.colorScheme.onSurface
                                                )
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    OutlinedTextField(
                                        value = interests,
                                        onValueChange = { interests = it },
                                        label = { Text("Your interests (optional)") },
                                        placeholder = { Text("Comma-separated topics") },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_interests_input")
                                    )
                                }

                                CosmicGlassCard(goldHighlight = true) {
                                    Text(
                                        text = "Exploration Goals",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        suggestedGoals.forEach { goal ->
                                            val selected = explorationGoals.equals(goal, ignoreCase = true)
                                            FilterChip(
                                                selected = selected,
                                                onClick = { explorationGoals = goal },
                                                label = { Text(goal) }
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    OutlinedTextField(
                                        value = explorationGoals,
                                        onValueChange = { explorationGoals = it },
                                        label = { Text("What are you exploring right now? (optional)") },
                                        minLines = 2,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_goals_input")
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                // Bottom navigation controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step > 0) {
                        IconButton(
                            onClick = { step -= 1 },
                            modifier = Modifier.testTag("onboarding_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Previous step",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(48.dp))
                    }

                    Button(
                        onClick = {
                            if (step < 2) {
                                step += 1
                            } else {
                                onComplete(buildForm())
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.violetFill,
                            contentColor = Color(0xFFF5F3FF)
                        ),
                        modifier = Modifier.testTag("onboarding_primary_cta")
                    ) {
                        Text(
                            text = when (step) {
                                0 -> "Continue"
                                1 -> "Next: Curiosities"
                                else -> "Enter Innerverse"
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
            }
        }
    }
}
