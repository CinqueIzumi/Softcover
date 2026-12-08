package nl.rhaydus.softcover.feature.book_detail.presentation.collector

import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.component.sheet.openOrUpdate
import nl.rhaydus.softcover.core.component.sheet.requestClose
import nl.rhaydus.softcover.feature.book_detail.presentation.event.BookDetailEvent
import nl.rhaydus.softcover.feature.book_detail.presentation.mapper.recommendationCounts
import nl.rhaydus.softcover.feature.book_detail.presentation.mapper.toRecommendSheet
import nl.rhaydus.softcover.feature.book_detail.presentation.screenmodel.BookDetailDependencies
import nl.rhaydus.softcover.feature.book_detail.presentation.state.BookDetailLocalVariables
import nl.rhaydus.softcover.feature.book_detail.presentation.state.BookDetailUiState
import nl.rhaydus.toad.ActionScope

internal class RecommendSheetCollector : BookDetailCollector {
    override suspend fun onLaunch(
        scope: ActionScope<BookDetailUiState, BookDetailEvent, BookDetailLocalVariables>,
        dependencies: BookDetailDependencies,
    ) {
        combine(
            scope.state.map { it.book?.title to it.recommendSheet.draft },
            dependencies.observeRecommendersUseCase(),
            combine(
                dependencies.observeAllBookRecommendationsUseCase(),
                dependencies.getAllUserBooksUseCase().map { books -> books.map { it.id }.toSet() },
                ::recommendationCounts,
            ),
        ) { (title, draft), recommenders, counts ->
            RecommendSheetSnapshot(
                bookTitle = title,
                draft = draft,
                recommenders = recommenders,
                counts = counts,
            )
        }
            .distinctUntilChanged()
            .collectLatest { snapshot ->
                val title = snapshot.bookTitle

                scope.setState { state ->
                    val liveDraft = state.recommendSheet.draft
                    val sheet = state.recommendSheet.sheet

                    state.copy(
                        recommendSheet = state.recommendSheet.copy(
                            sheet = if (title == null || snapshot.draft == null || liveDraft == null) {
                                sheet.requestClose()
                            } else {
                                sheet.openOrUpdate(
                                    model = liveDraft.toRecommendSheet(
                                        bookTitle = title,
                                        recommenders = snapshot.recommenders,
                                        counts = snapshot.counts,
                                    ),
                                )
                            },
                        ),
                    )
                }
            }
    }
}
