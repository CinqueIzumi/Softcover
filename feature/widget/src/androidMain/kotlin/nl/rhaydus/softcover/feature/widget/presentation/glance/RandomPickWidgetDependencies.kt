package nl.rhaydus.softcover.feature.widget.presentation.glance

import nl.rhaydus.softcover.feature.widget.domain.usecase.ObserveRandomPickCandidatesUseCase
import nl.rhaydus.softcover.feature.widget.domain.usecase.ShuffleRandomPickUseCase

internal class RandomPickWidgetDependencies(
    val environment: WidgetEnvironment,
    val repainter: WidgetRepainter,
    val observeRandomPickCandidates: ObserveRandomPickCandidatesUseCase,
    val shuffleRandomPick: ShuffleRandomPickUseCase,
)
