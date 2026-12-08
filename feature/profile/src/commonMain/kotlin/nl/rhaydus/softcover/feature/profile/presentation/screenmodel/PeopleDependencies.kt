package nl.rhaydus.softcover.feature.profile.presentation.screenmodel

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import nl.rhaydus.softcover.core.corpus.domain.usecase.CreateRecommenderUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveRecommendersUseCase
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveRecommenderStandingsUseCase
import nl.rhaydus.toad.ActionDependencies

internal class PeopleDependencies(
    val observeRecommenderStandingsUseCase: ObserveRecommenderStandingsUseCase,
    val observeRecommendersUseCase: ObserveRecommendersUseCase,
    val createRecommenderUseCase: CreateRecommenderUseCase,
    override val coroutineScope: CoroutineScope,
    override val mainDispatcher: CoroutineDispatcher,
) : ActionDependencies()
