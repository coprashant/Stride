package com.stride.app.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.stride.app.core.locale.AppLocale
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stride.app.R
import com.stride.app.core.Constants
import com.stride.app.core.math.BmiCategory
import com.stride.app.core.math.FitnessEstimator
import com.stride.app.domain.model.UnitSystem
import com.stride.app.domain.model.UserProfile
import com.stride.app.ui.common.IconBadge
import com.stride.app.ui.common.StrideCard
import com.stride.app.ui.format.Formatters
import com.stride.app.ui.settings.ChoiceChips
import com.stride.app.ui.settings.ChoiceOption
import com.stride.app.ui.settings.SliderRow
import java.util.Locale
import kotlin.math.roundToInt

private const val CM_PER_INCH = 2.54
private const val LB_PER_KG = 2.2046226

private fun cmToInches(cm: Int): Int = (cm / CM_PER_INCH).roundToInt()

private fun inchesToCm(inches: Int): Int = (inches * CM_PER_INCH).roundToInt()

private fun kgToLb(kg: Int): Int = (kg * LB_PER_KG).roundToInt()

private fun lbToKg(lb: Int): Int = (lb / LB_PER_KG).roundToInt()

@Composable
fun OnboardingScreen(viewModel: OnboardingViewModel = hiltViewModel()) {
    val form by viewModel.form.collectAsStateWithLifecycle()
    var bodyValid by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(Unit) { viewModel.prefillIfNeeded() }
    BackHandler(enabled = form.step > STEP_WELCOME) { viewModel.back() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        TopRow(step = form.step, onBack = viewModel::back)

        Box(modifier = Modifier.weight(1f)) {
            AnimatedContent(
                targetState = form.step,
                transitionSpec = {
                    val forward = targetState > initialState
                    (slideInHorizontally(tween(300)) { if (forward) it / 4 else -it / 4 } + fadeIn(tween(300))) togetherWith
                        (slideOutHorizontally(tween(200)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(200)))
                },
                label = "onboardingStep"
            ) { step ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (step) {
                        STEP_WELCOME -> WelcomeStep()
                        STEP_PRIVACY -> PrivacyStep()
                        STEP_BODY -> BodyStep(form, viewModel, onValidChange = { bodyValid = it })
                        STEP_GOAL -> GoalStep(form, viewModel)
                        else -> ReadyStep(form, viewModel)
                    }
                }
            }
        }

        BottomRow(
            step = form.step,
            bodyValid = bodyValid,
            onSkip = {
                when (form.step) {
                    STEP_BODY -> viewModel.skipBody()
                    STEP_GOAL -> viewModel.skipGoal()
                    else -> viewModel.skipAll()
                }
            },
            onNext = {
                when (form.step) {
                    STEP_BODY -> viewModel.confirmBody()
                    STEP_GOAL -> viewModel.confirmGoal()
                    STEP_READY -> viewModel.finish()
                    else -> viewModel.next()
                }
            }
        )
    }
}

@Composable
private fun TopRow(step: Int, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            if (step > STEP_WELCOME) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back)
                    )
                }
            }
        }
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(STEP_COUNT) { index ->
                val width by animateDpAsState(if (index == step) 28.dp else 8.dp, label = "dotWidth")
                Box(
                    modifier = Modifier
                        .width(width)
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (index <= step) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        )
                )
            }
        }
        Spacer(modifier = Modifier.size(48.dp))
    }
}

@Composable
private fun BottomRow(step: Int, bodyValid: Boolean, onSkip: () -> Unit, onNext: () -> Unit) {
    val isLast = step == STEP_READY
    val canNext = step != STEP_BODY || bodyValid
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!isLast) {
            TextButton(onClick = onSkip) {
                Text(
                    text = stringResource(
                        if (step == STEP_BODY || step == STEP_GOAL) R.string.onb_skip else R.string.onb_skip_intro
                    )
                )
            }
            Spacer(modifier = Modifier.weight(1f))
        }
        Button(
            onClick = onNext,
            enabled = canNext,
            modifier = if (isLast) Modifier.fillMaxWidth() else Modifier
        ) {
            Text(
                text = stringResource(
                    when (step) {
                        STEP_WELCOME -> R.string.onb_get_started
                        STEP_READY -> R.string.onb_finish
                        else -> R.string.onb_next
                    }
                )
            )
        }
    }
}

@Composable
private fun StepTitle(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = title, style = MaterialTheme.typography.headlineMedium)
        Text(
            text = body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AppIcon(size: Dp) {
    val context = LocalContext.current
    val px = with(LocalDensity.current) { size.roundToPx() }
    val image = remember(px) {
        runCatching {
            ContextCompat.getDrawable(context, R.mipmap.ic_launcher)?.toBitmap(px, px)?.asImageBitmap()
        }.getOrNull()
    }
    if (image != null) {
        Image(
            bitmap = image,
            contentDescription = null,
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(size * 0.24f))
        )
    }
}

@Composable
private fun WelcomeStep() {
    val activeLanguage = LocalConfiguration.current.locales[0].language
    val selectedLanguage = when (activeLanguage) {
        "zh" -> "zh-CN"
        "en", "ne", "hi", "es" -> activeLanguage
        else -> "en"
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        AppIcon(size = 112.dp)
        Text(
            text = stringResource(R.string.onb_welcome_title),
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(R.string.onb_welcome_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.settings_language),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        // The activity restarts by itself after the locale changes and the form is kept
        val languageContext = LocalContext.current
        ChoiceChips(
            options = listOf(
                ChoiceOption("en", stringResource(R.string.language_english)),
                ChoiceOption("ne", stringResource(R.string.language_nepali)),
                ChoiceOption("hi", stringResource(R.string.language_hindi)),
                ChoiceOption("es", stringResource(R.string.language_spanish)),
                ChoiceOption("zh-CN", stringResource(R.string.language_chinese))
            ),
            selected = selectedLanguage,
            onSelect = { tag -> AppLocale.apply(languageContext, tag) }
        )
    }
}

@Composable
private fun PrivacyStep() {
    StepTitle(
        title = stringResource(R.string.onb_privacy_title),
        body = stringResource(R.string.onb_privacy_body)
    )
    PrivacyPoint(
        icon = Icons.Filled.Lock,
        title = stringResource(R.string.onb_privacy_local_title),
        body = stringResource(R.string.onb_privacy_local_body)
    )
    PrivacyPoint(
        icon = Icons.Filled.VisibilityOff,
        title = stringResource(R.string.onb_privacy_clean_title),
        body = stringResource(R.string.onb_privacy_clean_body)
    )
    PrivacyPoint(
        icon = Icons.Filled.LocationOn,
        title = stringResource(R.string.onb_privacy_location_title),
        body = stringResource(R.string.onb_privacy_location_body)
    )
}

@Composable
private fun PrivacyPoint(icon: ImageVector, title: String, body: String) {
    StrideCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            IconBadge(
                icon = icon,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                background = MaterialTheme.colorScheme.primaryContainer
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BodyStep(
    form: OnboardingForm,
    viewModel: OnboardingViewModel,
    onValidChange: (Boolean) -> Unit
) {
    val imperial = form.units == UnitSystem.IMPERIAL

    // Text boxes restart from the saved numbers whenever the unit changes
    var heightText by rememberSaveable(form.units) {
        mutableStateOf(if (imperial) (cmToInches(form.heightCm) / 12).toString() else form.heightCm.toString())
    }
    var inchText by rememberSaveable(form.units) {
        mutableStateOf((cmToInches(form.heightCm) % 12).toString())
    }
    var weightText by rememberSaveable(form.units) {
        mutableStateOf(if (imperial) kgToLb(form.weightKg).toString() else form.weightKg.toString())
    }

    val typedCm: Int? = if (imperial) {
        val feet = heightText.toIntOrNull()
        val inches = if (inchText.isBlank()) 0 else inchText.toIntOrNull()
        if (feet != null && inches != null && inches in 0..11) inchesToCm(feet * 12 + inches) else null
    } else {
        heightText.toIntOrNull()
    }
    val heightCm: Int? = typedCm?.takeIf { it in Constants.MIN_HEIGHT_CM..Constants.MAX_HEIGHT_CM }

    val weightKg: Int? = weightText.toIntOrNull()
        ?.let { if (imperial) lbToKg(it) else it }
        ?.takeIf { it in Constants.MIN_WEIGHT_KG..Constants.MAX_WEIGHT_KG }

    LaunchedEffect(heightCm, weightKg) {
        onValidChange(heightCm != null && weightKg != null)
        if (heightCm != null) viewModel.setHeight(heightCm)
        if (weightKg != null) viewModel.setWeight(weightKg)
    }

    StepTitle(
        title = stringResource(R.string.onb_body_title),
        body = stringResource(R.string.onb_body_why)
    )

    StrideCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !imperial,
                    onClick = { viewModel.setUnits(UnitSystem.METRIC) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) { Text(text = stringResource(R.string.units_metric)) }
                SegmentedButton(
                    selected = imperial,
                    onClick = { viewModel.setUnits(UnitSystem.IMPERIAL) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) { Text(text = stringResource(R.string.units_imperial)) }
            }

            OutlinedTextField(
                value = form.name,
                onValueChange = viewModel::setName,
                label = { Text(text = stringResource(R.string.settings_name)) },
                supportingText = { Text(text = stringResource(R.string.onb_name_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (imperial) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NumberBox(
                        value = heightText,
                        label = stringResource(R.string.onb_feet),
                        isError = heightCm == null,
                        onChange = { heightText = it },
                        modifier = Modifier.weight(1f)
                    )
                    NumberBox(
                        value = inchText,
                        label = stringResource(R.string.onb_inches),
                        isError = heightCm == null,
                        onChange = { inchText = it },
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                NumberBox(
                    value = heightText,
                    label = stringResource(R.string.settings_height) + " " + stringResource(R.string.onb_unit_cm),
                    isError = heightCm == null,
                    onChange = { heightText = it },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            NumberBox(
                value = weightText,
                label = stringResource(R.string.settings_weight) + " " +
                    stringResource(if (imperial) R.string.onb_unit_lb else R.string.onb_unit_kg),
                isError = weightKg == null,
                onChange = { weightText = it },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    BodySummary(heightCm = form.heightCm, weightKg = form.weightKg, units = form.units)
}

@Composable
private fun NumberBox(
    value: String,
    label: String,
    isError: Boolean,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input -> onChange(input.filter { it.isDigit() }.take(3)) },
        label = { Text(text = label, maxLines = 1) },
        singleLine = true,
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier
    )
}

// Live numbers so the person sees why height and weight matter
@Composable
internal fun BodySummary(heightCm: Int, weightKg: Int, units: UnitSystem, modifier: Modifier = Modifier) {
    val profile = UserProfile(heightCm = heightCm, weightKg = weightKg)
    val imperial = units == UnitSystem.IMPERIAL
    val strideCm = (profile.strideLengthMeters * 100.0).roundToInt()
    val strideText = if (imperial) {
        Formatters.number(cmToInches(strideCm)) + " " + stringResource(R.string.onb_unit_in)
    } else {
        Formatters.number(strideCm) + " " + stringResource(R.string.onb_unit_cm)
    }
    val bmi = FitnessEstimator.bmi(profile)
    val category = stringResource(
        when (FitnessEstimator.bmiCategory(bmi)) {
            BmiCategory.UNDERWEIGHT -> R.string.bmi_underweight
            BmiCategory.NORMAL -> R.string.bmi_normal
            BmiCategory.OVERWEIGHT -> R.string.bmi_overweight
            BmiCategory.OBESE -> R.string.bmi_obese
        }
    )
    val bmiText = String.format(Locale.getDefault(), "%.1f", bmi)

    StrideCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(R.string.onb_stride_line, strideText),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = stringResource(R.string.onb_bmi_line, bmiText, category),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = stringResource(R.string.onb_bmi_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
private fun GoalStep(form: OnboardingForm, viewModel: OnboardingViewModel) {
    StepTitle(
        title = stringResource(R.string.onb_goal_title),
        body = stringResource(R.string.onb_goal_body)
    )

    val presets = listOf(5_000, 7_500, 10_000, 12_500, 15_000)
    StrideCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ChoiceChips(
                options = presets.map { ChoiceOption(it, Formatters.groupedNumber(it.toLong())) },
                selected = form.goal,
                onSelect = viewModel::setGoal
            )
            SliderRow(
                title = stringResource(R.string.settings_goal),
                valueText = { stringResource(R.string.settings_goal_value, Formatters.groupedNumber(it.toLong())) },
                value = form.goal,
                range = 2_000..30_000,
                step = 500,
                onSave = viewModel::setGoal
            )
        }
    }

    val profile = UserProfile(heightCm = form.heightCm, weightKg = form.weightKg)
    val meters = FitnessEstimator.distanceMeters(form.goal, profile)
    val distance = Formatters.distanceValue(meters, form.units) + " " +
        stringResource(if (form.units == UnitSystem.METRIC) R.string.unit_km else R.string.unit_mi)
    val kcal = Formatters.groupedNumber(FitnessEstimator.calories(form.goal, profile).toLong())
    Text(
        text = stringResource(R.string.onb_goal_estimate, distance, kcal),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun ReadyStep(form: OnboardingForm, viewModel: OnboardingViewModel) {
    val title = if (form.name.isBlank()) {
        stringResource(R.string.onb_ready_title)
    } else {
        stringResource(R.string.onb_ready_title_name, form.name.trim())
    }
    StepTitle(title = title, body = stringResource(R.string.onb_ready_body))

    StrideCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            IconBadge(
                icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                background = MaterialTheme.colorScheme.primaryContainer
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.onb_perm_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = stringResource(R.string.onb_perm_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    Text(
        text = stringResource(R.string.onb_legal_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    if (viewModel.oem.aggressive) {
        StrideCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                IconBadge(
                    icon = Icons.Filled.BatteryAlert,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    background = MaterialTheme.colorScheme.tertiaryContainer
                )
                Text(
                    text = stringResource(R.string.onb_oem_note, viewModel.oem.label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        }
    }
}
