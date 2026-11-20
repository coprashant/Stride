package com.stride.app.domain.usecase

import com.stride.app.core.date.AdDateProvider
import com.stride.app.core.dispatcher.DispatcherProvider
import com.stride.app.domain.logic.StreakCalculator
import com.stride.app.domain.model.StreakInfo
import com.stride.app.domain.repository.StepRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn

class ObserveStreakUseCase @Inject constructor(
    private val stepRepository: StepRepository,
    private val dateProvider: AdDateProvider,
    private val dispatchers: DispatcherProvider
) {
    operator fun invoke(): Flow<StreakInfo> {
        return combine(stepRepository.observeHistory(), dateProvider.observeToday()) { history, today ->
            StreakCalculator.calculate(history, today)
        }.distinctUntilChanged().flowOn(dispatchers.default)
    }
}
