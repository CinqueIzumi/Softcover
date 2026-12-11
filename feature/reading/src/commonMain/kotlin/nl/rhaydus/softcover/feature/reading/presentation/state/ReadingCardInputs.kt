package nl.rhaydus.softcover.feature.reading.presentation.state

import nl.rhaydus.softcover.core.domain.model.DateStyle

internal data class ReadingCardInputs(
    val dateStyle: DateStyle,
    val failedMutationBookIds: Set<Int>,
    val canStartSession: Boolean,
)
