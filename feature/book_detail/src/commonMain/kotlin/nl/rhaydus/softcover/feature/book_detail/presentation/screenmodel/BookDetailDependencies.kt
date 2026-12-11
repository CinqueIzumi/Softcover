package nl.rhaydus.softcover.feature.book_detail.presentation.screenmodel

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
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
import nl.rhaydus.softcover.core.presentation.removal.UndoableBookRemover
import nl.rhaydus.softcover.core.presentation.session.ActiveSessionController
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveUserProfileDataUseCase
import nl.rhaydus.softcover.core.progresssheet.presentation.ProgressSheetSlice
import nl.rhaydus.softcover.core.progresssheet.presentation.mood.MoodMomentSheetSlice
import nl.rhaydus.softcover.feature.book_detail.domain.usecase.GetTopBookReviewsUseCase
import nl.rhaydus.softcover.feature.book_detail.domain.usecase.ObserveUserTagVocabularyUseCase
import nl.rhaydus.softcover.feature.book_detail.domain.usecase.RecordAppliedTagsUseCase
import nl.rhaydus.softcover.feature.book_detail.domain.usecase.SyncUserTagVocabularyUseCase
import nl.rhaydus.toad.ActionDependencies

internal class BookDetailDependencies(
    val recordBookProgressUseCase: RecordBookProgressUseCase,
    val updateBookEditionUseCase: UpdateBookEditionUseCase,
    val fetchBookByIdUseCase: FetchBookByIdUseCase,
    val getEditionsByBookIdUseCase: GetEditionsByBookIdUseCase,
    val observeUserBookUseCase: ObserveUserBookUseCase,
    val markBookAsWantToReadUseCase: MarkBookAsWantToReadUseCase,
    val markBookAsReadingUseCase: MarkBookAsReadingUseCase,
    val markBookAsReadUseCase: MarkBookAsReadUseCase,
    val pauseBookUseCase: PauseBookUseCase,
    val didNotFinishBookUseCase: DidNotFinishBookUseCase,
    val activeSessionController: ActiveSessionController,
    val saveBookVerdictUseCase: SaveBookVerdictUseCase,
    val undoableBookRemover: UndoableBookRemover,
    val getDateStyleAsFlowUseCase: GetDateStyleAsFlowUseCase,
    val getLibraryTabOrderAsFlowUseCase: GetLibraryTabOrderAsFlowUseCase,
    val observeListSummariesUseCase: ObserveListSummariesUseCase,
    val observeListEntriesForBooksUseCase: ObserveListEntriesForBooksUseCase,
    val observeCurrentDateUseCase: ObserveCurrentDateUseCase,
    val setEditionAsOwnedUseCase: SetEditionAsOwnedUseCase,
    val addBookToListUseCase: AddBookToListUseCase,
    val removeBookFromListUseCase: RemoveBookFromListUseCase,
    val observeBookDeadlineUseCase: ObserveBookDeadlineUseCase,
    val setBookDeadlineUseCase: SetBookDeadlineUseCase,
    val clearBookDeadlineUseCase: ClearBookDeadlineUseCase,
    val getTopBookReviewsUseCase: GetTopBookReviewsUseCase,
    val observeReadingJournalHistoryUseCase: ObserveReadingJournalHistoryUseCase,
    val syncReadingJournalUseCase: SyncReadingJournalUseCase,
    val updateBookReviewUseCase: UpdateBookReviewUseCase,
    val observeUserProfileDataUseCase: ObserveUserProfileDataUseCase,
    val observeUserTagsForBookUseCase: ObserveUserTagsForBookUseCase,
    val refreshUserTagsForBookUseCase: RefreshUserTagsForBookUseCase,
    val saveUserTagsUseCase: SaveUserTagsUseCase,
    val progressSheetSlice: ProgressSheetSlice,
    val observeUserTagVocabularyUseCase: ObserveUserTagVocabularyUseCase,
    val syncUserTagVocabularyUseCase: SyncUserTagVocabularyUseCase,
    val recordAppliedTagsUseCase: RecordAppliedTagsUseCase,
    val addQuoteUseCase: AddQuoteUseCase,
    val deleteQuoteUseCase: DeleteQuoteUseCase,
    val observeBookQuotesUseCase: ObserveBookQuotesUseCase,
    val refreshBookQuotesUseCase: RefreshBookQuotesUseCase,
    val loadSimilarBooksPageUseCase: LoadSimilarBooksPageUseCase,
    val observeShelvedBookIdsUseCase: ObserveShelvedBookIdsUseCase,
    val observeBookTraitsUseCase: ObserveBookTraitsUseCase,
    val getBookTraitsUseCase: GetBookTraitsUseCase,
    val saveBookTraitsUseCase: SaveBookTraitsUseCase,
    val observeBookCopyUseCase: ObserveBookCopyUseCase,
    val observeBookRecommendationsUseCase: ObserveBookRecommendationsUseCase,
    val observeLibraryRecommendationCountsUseCase: ObserveLibraryRecommendationCountsUseCase,
    val observeRecommendersUseCase: ObserveRecommendersUseCase,
    val saveBookRecommendationsUseCase: SaveBookRecommendationsUseCase,
    val getBookCopyUseCase: GetBookCopyUseCase,
    val saveBookCopyUseCase: SaveBookCopyUseCase,
    val observeDidNotFinishReasonsUseCase: ObserveDidNotFinishReasonsUseCase,
    val getDidNotFinishReasonsUseCase: GetDidNotFinishReasonsUseCase,
    val saveDidNotFinishReasonsUseCase: SaveDidNotFinishReasonsUseCase,
    val observeBookMoodsUseCase: ObserveBookMoodsUseCase,
    val saveBookMoodsUseCase: SaveBookMoodsUseCase,
    val observeMoodMomentsUseCase: ObserveMoodMomentsUseCase,
    val observeOwnMoodWordsUseCase: ObserveOwnMoodWordsUseCase,
    val moodMomentSheetSlice: MoodMomentSheetSlice,
    val getCurrenciesUseCase: GetCurrenciesUseCase,
    val getUsualCurrencyAsFlowUseCase: GetUsualCurrencyAsFlowUseCase,
    val offlineCopy: OfflineCopy,
    override val coroutineScope: CoroutineScope,
    override val mainDispatcher: CoroutineDispatcher,
) : ActionDependencies()
