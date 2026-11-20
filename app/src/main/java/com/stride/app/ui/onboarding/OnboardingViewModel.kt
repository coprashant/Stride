package com.stride.app.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stride.app.core.Constants
import com.stride.app.core.battery.BatteryHelper
import com.stride.app.core.oem.Oem
import com.stride.app.domain.model.UnitSystem
import com.stride.app.domain.repository.SettingsRepository
import com.stride.app.widget.WidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val STEP_WELCOME = 0
const val STEP_PRIVACY = 1
const val STEP_BODY = 2
const val STEP_GOAL = 3
const val STEP_READY = 4
const val STEP_COUNT = 5

// Everything typed in the flow stays here until the last step
data class OnboardingForm(
    val step: Int = STEP_WELCOME,
    val name: String = "",
    val units: UnitSystem = UnitSystem.METRIC,
    val heightCm: Int = Constants.DEFAULT_HEIGHT_CM,
    val weightKg: Int = Constants.DEFAULT_WEIGHT_KG,
    val goal: Int = Constants.DEFAULT_GOAL,
    // A skipped step keeps the saved value
    val applyBody: Boolean = false,
    val applyGoal: Boolean = false,
    val prefilled: Boolean = false,
    val finished: Boolean = false
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val widgetUpdater: WidgetUpdater,
    batteryHelper: BatteryHelper
) : ViewModel() {

    private val _form = MutableStateFlow(OnboardingForm())
    val form: StateFlow<OnboardingForm> = _form.asStateFlow()

    val oem: Oem = batteryHelper.oem()

    // Loads saved values once so a replayed tour starts from the current profile
    fun prefillIfNeeded() {
        val current = _form.value
        if (current.prefilled && !current.finished) return
        viewModelScope.launch {
            val saved = settingsRepository.settings.first()
            _form.value = OnboardingForm(
                name = saved.displayName,
                units = saved.units,
                heightCm = saved.heightCm,
                weightKg = saved.weightKg,
                goal = saved.goal,
                prefilled = true
            )
        }
    }

    fun next() = _form.update { it.copy(step = (it.step + 1).coerceAtMost(STEP_READY)) }

    fun back() = _form.update { it.copy(step = (it.step - 1).coerceAtLeast(STEP_WELCOME)) }

    fun setName(value: String) = _form.update { it.copy(name = value.take(MAX_NAME)) }

    fun setUnits(value: UnitSystem) = _form.update { it.copy(units = value) }

    fun setHeight(cm: Int) = _form.update { it.copy(heightCm = cm) }

    fun setWeight(kg: Int) = _form.update { it.copy(weightKg = kg) }

    fun setGoal(value: Int) = _form.update { it.copy(goal = value) }

    // Next on the body step keeps what was typed
    fun confirmBody() = _form.update { it.copy(applyBody = true, step = STEP_GOAL) }

    fun skipBody() = _form.update { it.copy(applyBody = false, step = STEP_GOAL) }

    fun confirmGoal() = _form.update { it.copy(applyGoal = true, step = STEP_READY) }

    fun skipGoal() = _form.update { it.copy(applyGoal = false, step = STEP_READY) }

    // Skipping the info steps ends the whole flow with the saved values
    fun skipAll() = save(applyBody = false, applyGoal = false)

    fun finish() {
        val form = _form.value
        save(applyBody = form.applyBody, applyGoal = form.applyGoal)
    }

    private fun save(applyBody: Boolean, applyGoal: Boolean) {
        val form = _form.value
        _form.update { it.copy(finished = true) }
        viewModelScope.launch {
            settingsRepository.update { saved ->
                saved.copy(
                    displayName = if (applyBody) form.name else saved.displayName,
                    units = if (applyBody) form.units else saved.units,
                    heightCm = if (applyBody) form.heightCm else saved.heightCm,
                    weightKg = if (applyBody) form.weightKg else saved.weightKg,
                    goal = if (applyGoal) form.goal else saved.goal,
                    onboardingDone = true
                )
            }
            widgetUpdater.refresh(force = true)
        }
    }

    private companion object {
        const val MAX_NAME = 30
    }
}
