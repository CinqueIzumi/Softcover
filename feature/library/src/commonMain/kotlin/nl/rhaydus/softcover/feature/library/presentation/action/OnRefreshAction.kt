package nl.rhaydus.softcover.feature.library.presentation.action

import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import nl.rhaydus.common.AppLog
import nl.rhaydus.softcover.core.domain.model.JournalSyncMode
import nl.rhaydus.softcover.core.domain.model.RefreshScope
import nl.rhaydus.softcover.core.domain.model.UserBookStatus
import nl.rhaydus.softcover.core.presentation.error.onApiFailure
import nl.rhaydus.softcover.core.presentation.model.LibraryTab
import nl.rhaydus.softcover.feature.library.presentation.event.LibraryEvent
import nl.rhaydus.softcover.feature.library.presentation.screenmodel.LibraryDependencies
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryLocalVariables
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryUiState
import nl.rhaydus.toad.ActionScope
import kotlin.time.Duration

internal class OnRefreshAction : LibraryAction {
    override suspend fun execute(
        dependencies: LibraryDependencies,
        scope: ActionScope<LibraryUiState, LibraryEvent, LibraryLocalVariables>,
    ) {
        val state: LibraryUiState = scope.currentState
        val selectedTab: LibraryTab? = state.visibleTabs.firstOrNull { it.id == state.selectedTabId }
        val refreshScope: RefreshScope = selectedTab.toRefreshScope()

        scope.setState { it.copy(isLoading = true) }

        coroutineScope {
            launch {
                dependencies.refreshLibraryUseCase(
                    scope = refreshScope,
                    journalSyncMode = refreshScope.toJournalSyncMode(),
                ).onApiFailure()
            }

            if (selectedTab.isWantToRead()) {
                launch {
                    dependencies.refreshRecommendedFeedUseCase(maxAge = Duration.ZERO)
                        .onFailure { error ->
                            AppLog.e(
                                error,
                                "Failed to refresh recommended books",
                            )
                        }
                }
            }
        }

        scope.setState { it.copy(isLoading = false) }
    }

    private fun LibraryTab?.isWantToRead(): Boolean =
        this is LibraryTab.Status && status == UserBookStatus.WANT_TO_READ

    private fun RefreshScope.toJournalSyncMode(): JournalSyncMode = when (this) {
        RefreshScope.All -> JournalSyncMode.Full
        is RefreshScope.ByStatuses,
        is RefreshScope.ByList,
        -> JournalSyncMode.Auto
    }

    private fun LibraryTab?.toRefreshScope(): RefreshScope = when (this) {
        null,
        LibraryTab.All,
        -> RefreshScope.All

        is LibraryTab.Status -> RefreshScope.ByStatuses(statuses = setOf(status))

        is LibraryTab.CustomList -> RefreshScope.ByList(listId = listId)
    }
}
