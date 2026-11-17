package com.stride.app.domain.usecase

import com.stride.app.core.date.BsDateConverter
import com.stride.app.domain.model.DualDate
import java.time.LocalDate
import javax.inject.Inject

class ConvertToDualDateUseCase @Inject constructor(
    private val converter: BsDateConverter
) {
    operator fun invoke(ad: LocalDate): DualDate = converter.toDualDate(ad)
}
