package nl.rhaydus.softcover.feature.profile.presentation.collector

import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import nl.rhaydus.softcover.core.book.domain.usecase.FillUnfetchedUserBooksUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveUnfetchedUserBookCountUseCase
import nl.rhaydus.softcover.core.component.callout.CalloutUiModel
import nl.rhaydus.softcover.feature.profile.presentation.mapper.libraryUpdateCallout
import nl.rhaydus.softcover.feature.profile.presentation.mapper.libraryUpdateFailedCallout

internal suspend fun runLibraryUpdate(
    observeUnfetchedUserBookCountUseCase: ObserveUnfetchedUserBookCountUseCase,
    fillUnfetchedUserBooksUseCase: FillUnfetchedUserBooksUseCase,
    onCallout: (CalloutUiModel?) -> Unit,
) {
    val total: Int = observeUnfetchedUserBookCountUseCase().firstOrNull() ?: 0

    if (total == 0) return

    coroutineScope {
        val progress = launch {
            observeUnfetchedUserBookCountUseCase().collect { remaining ->
                onCallout(
                    libraryUpdateCallout(
                        total = total,
                        remaining = remaining,
                    ),
                )
            }
        }

        fillUnfetchedUserBooksUseCase()

        progress.cancel()
    }

    val remaining: Int? = observeUnfetchedUserBookCountUseCase().firstOrNull()

    onCallout(if (remaining == 0) null else libraryUpdateFailedCallout())
}
