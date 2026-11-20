package com.stride.app.ui.dashboard.components

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.stride.app.R
import com.stride.app.core.Constants
import com.stride.app.domain.model.UnitSystem
import com.stride.app.domain.model.UserProfile

@Composable
fun SettingsDialog(
    currentGoal: Int,
    currentProfile: UserProfile,
    currentUnits: UnitSystem,
    onDismiss: () -> Unit,
    onSave: (goal: Int, heightCm: Int, weightKg: Int, units: UnitSystem) -> Unit
) {
    var goalText by rememberSaveable { mutableStateOf(currentGoal.toString()) }
    var heightText by rememberSaveable { mutableStateOf(currentProfile.heightCm.toString()) }
    var weightText by rememberSaveable { mutableStateOf(currentProfile.weightKg.toString()) }
    var unitsName by rememberSaveable { mutableStateOf(currentUnits.name) }

    val goal = goalText.toIntOrNull()?.takeIf { it in Constants.MIN_GOAL..Constants.MAX_GOAL }
    val height = heightText.toIntOrNull()?.takeIf { it in Constants.MIN_HEIGHT_CM..Constants.MAX_HEIGHT_CM }
    val weight = weightText.toIntOrNull()?.takeIf { it in Constants.MIN_WEIGHT_KG..Constants.MAX_WEIGHT_KG }
    val units = UnitSystem.fromName(unitsName)
    val isNepali = AppCompatDelegate.getApplicationLocales().toLanguageTags().startsWith("ne")

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NumberField(
                    value = goalText,
                    label = stringResource(R.string.settings_goal),
                    isError = goal == null,
                    onChange = { goalText = it }
                )
                NumberField(
                    value = heightText,
                    label = stringResource(R.string.settings_height),
                    isError = height == null,
                    onChange = { heightText = it }
                )
                NumberField(
                    value = weightText,
                    label = stringResource(R.string.settings_weight),
                    isError = weight == null,
                    onChange = { weightText = it }
                )

                Text(
                    text = stringResource(R.string.settings_units),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = units == UnitSystem.METRIC,
                        onClick = { unitsName = UnitSystem.METRIC.name },
                        shape = RoundedCornerShape(12.dp),
                        label = { Text(text = stringResource(R.string.units_metric)) }
                    )
                    FilterChip(
                        selected = units == UnitSystem.IMPERIAL,
                        onClick = { unitsName = UnitSystem.IMPERIAL.name },
                        shape = RoundedCornerShape(12.dp),
                        label = { Text(text = stringResource(R.string.units_imperial)) }
                    )
                }

                Text(
                    text = stringResource(R.string.settings_language),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !isNepali,
                        onClick = { setLanguage("en") },
                        shape = RoundedCornerShape(12.dp),
                        label = { Text(text = stringResource(R.string.language_english)) }
                    )
                    FilterChip(
                        selected = isNepali,
                        onClick = { setLanguage("ne") },
                        shape = RoundedCornerShape(12.dp),
                        label = { Text(text = stringResource(R.string.language_nepali)) }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = goal != null && height != null && weight != null,
                onClick = {
                    if (goal != null && height != null && weight != null) {
                        onSave(goal, height, weight, units)
                    }
                }
            ) {
                Text(text = stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_cancel))
            }
        }
    )
}

// Activity restarts automatically after locale update
private fun setLanguage(tag: String) {
    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
}

@Composable
private fun NumberField(
    value: String,
    label: String,
    isError: Boolean,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input -> onChange(input.filter { it.isDigit() }.take(6)) },
        label = { Text(text = label) },
        singleLine = true,
        isError = isError,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
            focusedBorderColor = MaterialTheme.colorScheme.primary
        ),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
    )
}