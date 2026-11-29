package nl.rhaydus.softcover.feature.profile.presentation.screenmodel

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import nl.rhaydus.softcover.core.corpus.domain.usecase.DeleteRecommenderUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveRecommendersUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.UpdateRecommenderUseCase
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveRecommenderPageUseCase
import nl.rhaydus.toad.ActionDependencies

internal class RecommenderDependencies(
    val recommenderId: Long,
    val observeRecommenderPageUseCase: ObserveRecommenderPageUseCase,
    val observeRecommendersUseCase: ObserveRecommendersUseCase,
    val updateRecommenderUseCase: UpdateRecommenderUseCase,
    val deleteRecommenderUseCase: DeleteRecommenderUseCase,
    override val coroutineScope: CoroutineScope,
    override val mainDispatcher: CoroutineDispatcher,
) : ActionDependencies()
