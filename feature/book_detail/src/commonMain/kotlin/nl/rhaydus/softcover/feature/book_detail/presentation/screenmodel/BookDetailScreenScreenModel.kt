package nl.rhaydus.softcover.feature.book_detail.presentation.screenmodel

import cafe.adriel.voyager.core.model.screenModelScope
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.core.book.domain.usecase.DidNotFinishBookUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.FetchBookByIdUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.GetEditionsByBookIdUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.LoadSimilarBooksPageUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.MarkBookAsReadUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.MarkBookAsReadingUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.MarkBookAsWantToReadUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveShelvedBookIdsUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveUserBookUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveUserTagsForBookUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.PauseBookUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.RecordBookProgressUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.RefreshUserTagsForBookUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.SaveBookVerdictUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.SaveUserTagsUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.UpdateBookEditionUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.UpdateBookReviewUseCase
import nl.rhaydus.softcover.core.component.state.OfflineCopy
import nl.rhaydus.softcover.core.corpus.domain.usecase.GetBookCopyUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.GetBookTraitsUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.GetDidNotFinishReasonsUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveBookCopyUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveBookMoodsUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveBookRecommendationsUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveBookTraitsUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveDidNotFinishReasonsUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveLibraryRecommendationCountsUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveMoodMomentsUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveOwnMoodWordsUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveRecommendersUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.SaveBookCopyUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.SaveBookMoodsUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.SaveBookRecommendationsUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.SaveBookTraitsUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.SaveDidNotFinishReasonsUseCase
import nl.rhaydus.softcover.core.deadlines.domain.usecase.ClearBookDeadlineUseCase
import nl.rhaydus.softcover.core.deadlines.domain.usecase.ObserveBookDeadlineUseCase
import nl.rhaydus.softcover.core.deadlines.domain.usecase.SetBookDeadlineUseCase
import nl.rhaydus.softcover.core.domain.util.ObserveCurrentDateUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.AddBookToListUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.ObserveListEntriesForBooksUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.ObserveListSummariesUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.RemoveBookFromListUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.SetEditionAsOwnedUseCase
import nl.rhaydus.softcover.core.personal.domain.usecase.AddQuoteUseCase
import nl.rhaydus.softcover.core.personal.domain.usecase.DeleteQuoteUseCase
import nl.rhaydus.softcover.core.personal.domain.usecase.ObserveBookQuotesUseCase
import nl.rhaydus.softcover.core.personal.domain.usecase.ObserveReadingJournalHistoryUseCase
import nl.rhaydus.softcover.core.personal.domain.usecase.RefreshBookQuotesUseCase
import nl.rhaydus.softcover.core.personal.domain.usecase.SyncReadingJournalUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetCurrenciesUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetDateStyleAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetLibraryTabOrderAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetUsualCurrencyAsFlowUseCase
import nl.rhaydus.softcover.core.presentation.model.BookInitialCover
import nl.rhaydus.softcover.core.presentation.removal.UndoableBookRemover
import nl.rhaydus.softcover.core.presentation.session.ActiveSessionController
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveUserProfileDataUseCase
import nl.rhaydus.softcover.core.progresssheet.presentation.ProgressSheetSlice
import nl.rhaydus.softcover.core.progresssheet.presentation.mood.MoodMomentSheetSlice
import nl.rhaydus.softcover.core.uibinding.verdict.VerdictSheetContext
import nl.rhaydus.softcover.feature.book_detail.domain.usecase.GetTopBookReviewsUseCase
import nl.rhaydus.softcover.feature.book_detail.domain.usecase.ObserveUserTagVocabularyUseCase
import nl.rhaydus.softcover.feature.book_detail.domain.usecase.RecordAppliedTagsUseCase
import nl.rhaydus.softcover.feature.book_detail.domain.usecase.SyncUserTagVocabularyUseCase
import nl.rhaydus.softcover.feature.book_detail.presentation.action.BookDetailAction
import nl.rhaydus.softcover.feature.book_detail.presentation.action.FetchBookReviewsAction
import nl.rhaydus.softcover.feature.book_detail.presentation.action.InitializeBookWithIdAction
import nl.rhaydus.softcover.feature.book_detail.presentation.collector.BookDetailCollector
import nl.rhaydus.softcover.feature.book_detail.presentation.collector.withCoverModels
import nl.rhaydus.softcover.feature.book_detail.presentation.event.BookDetailEvent
import nl.rhaydus.softcover.feature.book_detail.presentation.state.BookDetailLocalVariables
import nl.rhaydus.softcover.feature.book_detail.presentation.state.BookDetailUiState
import nl.rhaydus.toad.ToadScreenModel

internal class BookDetailScreenScreenModel(
    private val bookId: Int,
    initialCover: BookInitialCover?,
    transitionSurface: String?,
    showVerdictSheet: Boolean,
    fetchBookByIdUseCase: FetchBookByIdUseCase,
    getEditionsByBookIdUseCase: GetEditionsByBookIdUseCase,
    updateBookEditionUseCase: UpdateBookEditionUseCase,
    recordBookProgressUseCase: RecordBookProgressUseCase,
    observeUserBookUseCase: ObserveUserBookUseCase,
    markBookAsWantToReadUseCase: MarkBookAsWantToReadUseCase,
    markBookAsReadingUseCase: MarkBookAsReadingUseCase,
    undoableBookRemover: UndoableBookRemover,
    markBookAsReadUseCase: MarkBookAsReadUseCase,
    pauseBookUseCase: PauseBookUseCase,
    didNotFinishBookUseCase: DidNotFinishBookUseCase,
    activeSessionController: ActiveSessionController,
    saveBookVerdictUseCase: SaveBookVerdictUseCase,
    getDateStyleAsFlowUseCase: GetDateStyleAsFlowUseCase,
    getLibraryTabOrderAsFlowUseCase: GetLibraryTabOrderAsFlowUseCase,
    observeListSummariesUseCase: ObserveListSummariesUseCase,
    observeListEntriesForBooksUseCase: ObserveListEntriesForBooksUseCase,
    observeCurrentDateUseCase: ObserveCurrentDateUseCase,
    setEditionAsOwnedUseCase: SetEditionAsOwnedUseCase,
    addBookToListUseCase: AddBookToListUseCase,
    removeBookFromListUseCase: RemoveBookFromListUseCase,
    observeBookDeadlineUseCase: ObserveBookDeadlineUseCase,
    setBookDeadlineUseCase: SetBookDeadlineUseCase,
    clearBookDeadlineUseCase: ClearBookDeadlineUseCase,
    getTopBookReviewsUseCase: GetTopBookReviewsUseCase,
    observeReadingJournalHistoryUseCase: ObserveReadingJournalHistoryUseCase,
    syncReadingJournalUseCase: SyncReadingJournalUseCase,
    updateBookReviewUseCase: UpdateBookReviewUseCase,
    observeUserProfileDataUseCase: ObserveUserProfileDataUseCase,
    observeUserTagsForBookUseCase: ObserveUserTagsForBookUseCase,
    refreshUserTagsForBookUseCase: RefreshUserTagsForBookUseCase,
    saveUserTagsUseCase: SaveUserTagsUseCase,
    progressSheetSlice: ProgressSheetSlice,
    observeUserTagVocabularyUseCase: ObserveUserTagVocabularyUseCase,
    syncUserTagVocabularyUseCase: SyncUserTagVocabularyUseCase,
    recordAppliedTagsUseCase: RecordAppliedTagsUseCase,
    addQuoteUseCase: AddQuoteUseCase,
    deleteQuoteUseCase: DeleteQuoteUseCase,
    observeBookQuotesUseCase: ObserveBookQuotesUseCase,
    refreshBookQuotesUseCase: RefreshBookQuotesUseCase,
    loadSimilarBooksPageUseCase: LoadSimilarBooksPageUseCase,
    observeShelvedBookIdsUseCase: ObserveShelvedBookIdsUseCase,
    observeBookTraitsUseCase: ObserveBookTraitsUseCase,
    getBookTraitsUseCase: GetBookTraitsUseCase,
    saveBookTraitsUseCase: SaveBookTraitsUseCase,
    observeBookCopyUseCase: ObserveBookCopyUseCase,
    observeBookRecommendationsUseCase: ObserveBookRecommendationsUseCase,
    observeLibraryRecommendationCountsUseCase: ObserveLibraryRecommendationCountsUseCase,
    observeRecommendersUseCase: ObserveRecommendersUseCase,
    saveBookRecommendationsUseCase: SaveBookRecommendationsUseCase,
    getBookCopyUseCase: GetBookCopyUseCase,
    saveBookCopyUseCase: SaveBookCopyUseCase,
    observeDidNotFinishReasonsUseCase: ObserveDidNotFinishReasonsUseCase,
    getDidNotFinishReasonsUseCase: GetDidNotFinishReasonsUseCase,
    saveDidNotFinishReasonsUseCase: SaveDidNotFinishReasonsUseCase,
    observeBookMoodsUseCase: ObserveBookMoodsUseCase,
    saveBookMoodsUseCase: SaveBookMoodsUseCase,
    observeMoodMomentsUseCase: ObserveMoodMomentsUseCase,
    observeOwnMoodWordsUseCase: ObserveOwnMoodWordsUseCase,
    moodMomentSheetSlice: MoodMomentSheetSlice,
    getCurrenciesUseCase: GetCurrenciesUseCase,
    getUsualCurrencyAsFlowUseCase: GetUsualCurrencyAsFlowUseCase,
    offlineCopy: OfflineCopy,
    flows: List<BookDetailCollector>,
    appDispatchers: AppDispatchers,
) : ToadScreenModel<BookDetailUiState, BookDetailEvent, BookDetailDependencies, BookDetailCollector, BookDetailLocalVariables>(
        initialState = BookDetailUiState(
            bookId = bookId,
            transitionSurface = transitionSurface,
            initialCover = initialCover,
            scannedEditionId = initialCover?.scannedEditionId,
            verdictSheetContext = VerdictSheetContext.FINISHED.takeIf { showVerdictSheet },
        ).withCoverModels(),
        initialLocalVariables = BookDetailLocalVariables(),
        initializers = flows,
    ) {
    override val dependencies: BookDetailDependencies = BookDetailDependencies(
        coroutineScope = screenModelScope,
        mainDispatcher = appDispatchers.main,
        fetchBookByIdUseCase = fetchBookByIdUseCase,
        getEditionsByBookIdUseCase = getEditionsByBookIdUseCase,
        updateBookEditionUseCase = updateBookEditionUseCase,
        recordBookProgressUseCase = recordBookProgressUseCase,
        observeUserBookUseCase = observeUserBookUseCase,
        markBookAsWantToReadUseCase = markBookAsWantToReadUseCase,
        markBookAsReadingUseCase = markBookAsReadingUseCase,
        undoableBookRemover = undoableBookRemover,
        markBookAsReadUseCase = markBookAsReadUseCase,
        pauseBookUseCase = pauseBookUseCase,
        didNotFinishBookUseCase = didNotFinishBookUseCase,
        activeSessionController = activeSessionController,
        saveBookVerdictUseCase = saveBookVerdictUseCase,
        getDateStyleAsFlowUseCase = getDateStyleAsFlowUseCase,
        getLibraryTabOrderAsFlowUseCase = getLibraryTabOrderAsFlowUseCase,
        observeListSummariesUseCase = observeListSummariesUseCase,
        observeListEntriesForBooksUseCase = observeListEntriesForBooksUseCase,
        observeCurrentDateUseCase = observeCurrentDateUseCase,
        setEditionAsOwnedUseCase = setEditionAsOwnedUseCase,
        addBookToListUseCase = addBookToListUseCase,
        removeBookFromListUseCase = removeBookFromListUseCase,
        observeBookDeadlineUseCase = observeBookDeadlineUseCase,
        setBookDeadlineUseCase = setBookDeadlineUseCase,
        clearBookDeadlineUseCase = clearBookDeadlineUseCase,
        getTopBookReviewsUseCase = getTopBookReviewsUseCase,
        observeReadingJournalHistoryUseCase = observeReadingJournalHistoryUseCase,
        syncReadingJournalUseCase = syncReadingJournalUseCase,
        updateBookReviewUseCase = updateBookReviewUseCase,
        observeUserProfileDataUseCase = observeUserProfileDataUseCase,
        observeUserTagsForBookUseCase = observeUserTagsForBookUseCase,
        refreshUserTagsForBookUseCase = refreshUserTagsForBookUseCase,
        saveUserTagsUseCase = saveUserTagsUseCase,
        progressSheetSlice = progressSheetSlice,
        observeUserTagVocabularyUseCase = observeUserTagVocabularyUseCase,
        syncUserTagVocabularyUseCase = syncUserTagVocabularyUseCase,
        recordAppliedTagsUseCase = recordAppliedTagsUseCase,
        addQuoteUseCase = addQuoteUseCase,
        deleteQuoteUseCase = deleteQuoteUseCase,
        observeBookQuotesUseCase = observeBookQuotesUseCase,
        refreshBookQuotesUseCase = refreshBookQuotesUseCase,
        loadSimilarBooksPageUseCase = loadSimilarBooksPageUseCase,
        observeShelvedBookIdsUseCase = observeShelvedBookIdsUseCase,
        observeBookTraitsUseCase = observeBookTraitsUseCase,
        getBookTraitsUseCase = getBookTraitsUseCase,
        saveBookTraitsUseCase = saveBookTraitsUseCase,
        observeBookCopyUseCase = observeBookCopyUseCase,
        observeBookRecommendationsUseCase = observeBookRecommendationsUseCase,
        observeLibraryRecommendationCountsUseCase = observeLibraryRecommendationCountsUseCase,
        observeRecommendersUseCase = observeRecommendersUseCase,
        saveBookRecommendationsUseCase = saveBookRecommendationsUseCase,
        getBookCopyUseCase = getBookCopyUseCase,
        saveBookCopyUseCase = saveBookCopyUseCase,
        observeDidNotFinishReasonsUseCase = observeDidNotFinishReasonsUseCase,
        getDidNotFinishReasonsUseCase = getDidNotFinishReasonsUseCase,
        saveDidNotFinishReasonsUseCase = saveDidNotFinishReasonsUseCase,
        observeBookMoodsUseCase = observeBookMoodsUseCase,
        saveBookMoodsUseCase = saveBookMoodsUseCase,
        observeMoodMomentsUseCase = observeMoodMomentsUseCase,
        observeOwnMoodWordsUseCase = observeOwnMoodWordsUseCase,
        moodMomentSheetSlice = moodMomentSheetSlice,
        getCurrenciesUseCase = getCurrenciesUseCase,
        getUsualCurrencyAsFlowUseCase = getUsualCurrencyAsFlowUseCase,
        offlineCopy = offlineCopy,
    )

    init {
        startInitializers()

        dispatch(InitializeBookWithIdAction(id = bookId))

        dispatch(FetchBookReviewsAction(bookId = bookId))
    }

    fun runAction(action: BookDetailAction) = dispatch(action)
}
