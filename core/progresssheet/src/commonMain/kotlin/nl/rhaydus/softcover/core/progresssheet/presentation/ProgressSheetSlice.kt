package nl.rhaydus.softcover.core.progresssheet.presentation

import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import nl.rhaydus.common.currentLocalDateTime
import nl.rhaydus.softcover.core.component.progress.ProgressSheetEvent
import nl.rhaydus.softcover.core.component.progress.ProgressSheetStage
import nl.rhaydus.softcover.core.component.progress.ProgressSheetTab
import nl.rhaydus.softcover.core.component.sheet.SheetSession
import nl.rhaydus.softcover.core.component.sheet.openOrUpdate
import nl.rhaydus.softcover.core.component.sheet.requestClose
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.progressReachesEnd
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetConfirmFinishedBooksAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetLastUsedProgressUnitAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.SetLastUsedProgressUnitUseCase
import nl.rhaydus.softcover.core.uibinding.progress.ProgressTimeDraft
import nl.rhaydus.softcover.core.uibinding.progress.progressCurrentSeconds
import nl.rhaydus.softcover.core.uibinding.progress.progressPageText
import nl.rhaydus.softcover.core.uibinding.progress.progressPercentText
import nl.rhaydus.softcover.core.uibinding.progress.shiftedBy
import nl.rhaydus.softcover.core.uibinding.progress.shownProgressSheetTab
import nl.rhaydus.softcover.core.uibinding.progress.toActionAt
import nl.rhaydus.softcover.core.uibinding.progress.toProgressSheetTab
import nl.rhaydus.softcover.core.uibinding.progress.toProgressSheetUiModel
import nl.rhaydus.softcover.core.uibinding.progress.toProgressUnit
import nl.rhaydus.toad.ActionDependencies
import nl.rhaydus.toad.ActionScope
import nl.rhaydus.toad.LocalVariables
import nl.rhaydus.toad.UiEvent
import nl.rhaydus.toad.UiState

class ProgressSheetSlice internal constructor(
    private val getLastUsedProgressUnitAsFlowUseCase: GetLastUsedProgressUnitAsFlowUseCase,
    private val setLastUsedProgressUnitUseCase: SetLastUsedProgressUnitUseCase,
    private val getConfirmFinishedBooksAsFlowUseCase: GetConfirmFinishedBooksAsFlowUseCase,
) {
    suspend fun <S : UiState, E : UiEvent, D : ActionDependencies, V : LocalVariables> collect(
        host: ProgressSheetHost<S, E, D, V>,
        scope: ActionScope<S, E, V>,
    ) {
        coroutineScope {
            launch {
                collectLastUsedUnit(
                    host = host,
                    scope = scope,
                )
            }

            launch {
                getConfirmFinishedBooksAsFlowUseCase().collectLatest { confirmFinish ->
                    updateSheet(host, scope) { it.copy(confirmFinish = confirmFinish) }
                }
            }

            launch {
                collectSheetModel(
                    host = host,
                    scope = scope,
                )
            }
        }
    }

    suspend fun <S : UiState, E : UiEvent, D : ActionDependencies, V : LocalVariables> onEvent(
        event: ProgressSheetEvent,
        host: ProgressSheetHost<S, E, D, V>,
        dependencies: D,
        scope: ActionScope<S, E, V>,
    ) {
        when (event) {
            is ProgressSheetEvent.TabSelected -> {
                val book = host.bookOf(scope.currentState)

                updateSheet(host, scope) { sheet ->
                    sheet.withTab(
                        tab = event.tab,
                        shownTab = book?.shownProgressSheetTab(selectedTab = sheet.tab) ?: sheet.tab,
                    )
                }

                dependencies.launch {
                    setLastUsedProgressUnitUseCase(unit = event.tab.toProgressUnit())
                }
            }

            is ProgressSheetEvent.NumberChanged -> updateSheet(host, scope) { it.copy(numberDraft = event.text) }

            is ProgressSheetEvent.TimeChanged -> editTimeDraft(host, scope) { draft ->
                draft.withText(
                    unit = event.unit,
                    text = event.text,
                )
            }

            is ProgressSheetEvent.MinutesStepped -> editTimeDraft(host, scope) { draft ->
                draft.steppedMinutes(delta = event.delta)
            }

            is ProgressSheetEvent.WhenReadShifted -> {
                val now = currentLocalDateTime()

                updateSheet(host, scope) {
                    it.copy(
                        readAt = it.readAt.shiftedBy(
                            minutes = event.minutes,
                            now = now,
                        ),
                    )
                }
            }

            ProgressSheetEvent.WhenReadReset -> updateSheet(host, scope) { it.copy(readAt = null) }

            ProgressSheetEvent.UpdateRequested -> submit(
                host = host,
                dependencies = dependencies,
                scope = scope,
            )

            ProgressSheetEvent.MarkAsReadRequested -> if (host.sheetOf(scope.currentState).confirmFinish) {
                updateSheet(host, scope) { it.copy(stage = ProgressSheetStage.CONFIRM_FINISH) }
            } else {
                markAsRead(
                    host = host,
                    dependencies = dependencies,
                    scope = scope,
                )
            }

            ProgressSheetEvent.FinishConfirmed -> markAsRead(
                host = host,
                dependencies = dependencies,
                scope = scope,
            )

            ProgressSheetEvent.FinishCancelled -> updateSheet(host, scope) {
                it.copy(
                    stage = ProgressSheetStage.ENTRY,
                    numberDraft = null,
                    timeDraft = null,
                )
            }

            ProgressSheetEvent.Dismissed -> {
                host.awaitPendingWrite(
                    dependencies = dependencies,
                    scope = scope,
                )

                updateSheet(host, scope) {
                    it.copy(
                        requested = false,
                        session = SheetSession.Closed,
                        timeDraft = null,
                        numberDraft = null,
                        stage = ProgressSheetStage.ENTRY,
                    )
                }

                host.afterClose(
                    dependencies = dependencies,
                    scope = scope,
                )
            }
        }
    }

    private suspend fun <S : UiState, E : UiEvent, D : ActionDependencies, V : LocalVariables> collectLastUsedUnit(
        host: ProgressSheetHost<S, E, D, V>,
        scope: ActionScope<S, E, V>,
    ) {
        getLastUsedProgressUnitAsFlowUseCase().collectLatest { unit ->
            updateSheet(host, scope) { sheet ->
                if (sheet.numberDraft != null) {
                    sheet
                } else {
                    sheet.copy(tab = unit.toProgressSheetTab())
                }
            }
        }
    }

    private suspend fun <S : UiState, E : UiEvent, D : ActionDependencies, V : LocalVariables> collectSheetModel(
        host: ProgressSheetHost<S, E, D, V>,
        scope: ActionScope<S, E, V>,
    ) {
        scope.state
            .map { state ->
                val sheet = host.sheetOf(state)

                ProgressSheetSnapshot(
                    book = host.bookOf(state).takeIf { sheet.requested },
                    tab = sheet.tab,
                    timeDraft = sheet.timeDraft,
                    numberDraft = sheet.numberDraft,
                    readAt = sheet.readAt,
                    confirmFinish = sheet.confirmFinish,
                    stage = sheet.stage,
                )
            }
            .distinctUntilChanged()
            .collectLatest { snapshot ->
                val book = snapshot.book

                scope.setState { state ->
                    val sheet = host.sheetOf(state)

                    val session = if (book == null || sheet.requested.not() || host.bookOf(state) == null) {
                        sheet.session.requestClose()
                    } else {
                        sheet.session.openOrUpdate(
                            model = book.toProgressSheetUiModel(
                                selectedTab = snapshot.tab,
                                timeDraft = snapshot.timeDraft,
                                numberDraft = snapshot.numberDraft,
                                readAt = snapshot.readAt,
                                asksBeforeFinish = snapshot.confirmFinish,
                                stage = snapshot.stage,
                            ),
                        )
                    }

                    host.withSheet(
                        state = state,
                        sheet = sheet.copy(session = session),
                    )
                }
            }
    }

    private fun <S : UiState, E : UiEvent, D : ActionDependencies, V : LocalVariables> updateSheet(
        host: ProgressSheetHost<S, E, D, V>,
        scope: ActionScope<S, E, V>,
        transform: (ProgressSheetState) -> ProgressSheetState,
    ) {
        scope.setState { state ->
            host.withSheet(
                state = state,
                sheet = transform(host.sheetOf(state)),
            )
        }
    }

    private fun <S : UiState, E : UiEvent, D : ActionDependencies, V : LocalVariables> editTimeDraft(
        host: ProgressSheetHost<S, E, D, V>,
        scope: ActionScope<S, E, V>,
        edit: (ProgressTimeDraft) -> ProgressTimeDraft,
    ) {
        val book = host.bookOf(scope.currentState) ?: return

        updateSheet(host, scope) { sheet ->
            sheet.copy(
                timeDraft = edit(
                    ProgressTimeDraft.resolve(
                        stored = sheet.timeDraft,
                        currentSeconds = book.progressCurrentSeconds,
                    ),
                ),
            )
        }
    }

    /**
     * Without "Confirm finished books" the footer button closes the sheet itself. With it the sheet stays
     * open, so this closes it after an update that does not reach the end, and turns to the finish
     * question after one that does.
     */
    private suspend fun <S : UiState, E : UiEvent, D : ActionDependencies, V : LocalVariables> submit(
        host: ProgressSheetHost<S, E, D, V>,
        dependencies: D,
        scope: ActionScope<S, E, V>,
    ) {
        val book = host.bookOf(scope.currentState) ?: return

        val sheet = host.sheetOf(scope.currentState)

        val entry = entryOf(
            book = book,
            sheet = sheet,
        )

        val reachesEnd = entry != null && book.progressReachesEnd(
            newPage = entry.newPage,
            newSeconds = entry.newSeconds,
        )

        if (sheet.confirmFinish && reachesEnd) {
            updateSheet(host, scope) { it.copy(stage = ProgressSheetStage.CONFIRM_FINISH) }

            return
        }

        if (entry != null) {
            host.record(
                book = book,
                entry = entry,
                dependencies = dependencies,
                scope = scope,
            )
        }

        if (sheet.confirmFinish) {
            close(
                host,
                scope,
            )
        }
    }

    private suspend fun <S : UiState, E : UiEvent, D : ActionDependencies, V : LocalVariables> markAsRead(
        host: ProgressSheetHost<S, E, D, V>,
        dependencies: D,
        scope: ActionScope<S, E, V>,
    ) {
        val book = host.bookOf(scope.currentState) ?: return

        host.markAsRead(
            book = book,
            actionAt = host.sheetOf(scope.currentState).readAt.toActionAt(),
            dependencies = dependencies,
            scope = scope,
        )
    }

    /** The sheet's hide animation follows, and its [ProgressSheetEvent.Dismissed] resets the rest. */
    private fun <S : UiState, E : UiEvent, D : ActionDependencies, V : LocalVariables> close(
        host: ProgressSheetHost<S, E, D, V>,
        scope: ActionScope<S, E, V>,
    ) {
        updateSheet(host, scope) { it.copy(requested = false) }
    }

    private fun entryOf(
        book: Book,
        sheet: ProgressSheetState,
    ): ProgressEntry? {
        val actionAt = sheet.readAt.toActionAt()

        return when (book.shownProgressSheetTab(selectedTab = sheet.tab)) {
            ProgressSheetTab.PAGE -> pageEntry(
                page = sheet.numberDraft ?: book.progressPageText,
                actionAt = actionAt,
            )

            ProgressSheetTab.PERCENTAGE -> percentageEntry(
                book = book,
                percentage = sheet.numberDraft ?: book.progressPercentText,
                actionAt = actionAt,
            )

            ProgressSheetTab.TIME -> {
                val draft = ProgressTimeDraft.resolve(
                    stored = sheet.timeDraft,
                    currentSeconds = book.progressCurrentSeconds,
                )

                timeEntry(
                    book = book,
                    hours = draft.hours,
                    minutes = draft.minutes,
                    seconds = draft.seconds,
                    actionAt = actionAt,
                )
            }
        }
    }
}
