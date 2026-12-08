package nl.rhaydus.softcover.orchestration.usecase

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.common.runCatchingLogged
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.account.RefreshLibraryUseCase
import nl.rhaydus.softcover.core.domain.model.ApplicationScope
import nl.rhaydus.softcover.core.domain.model.BookList
import nl.rhaydus.softcover.core.domain.model.JournalSyncMode
import nl.rhaydus.softcover.core.domain.model.ListBook
import nl.rhaydus.softcover.core.domain.model.RefreshScope
import nl.rhaydus.softcover.core.domain.model.UserBookStatus
import nl.rhaydus.softcover.core.identity.domain.usecase.GetUserIdUseCase
import nl.rhaydus.softcover.core.lists.domain.model.ListsRefreshResult
import nl.rhaydus.softcover.core.lists.domain.repository.ListsRepository
import nl.rhaydus.softcover.core.personal.domain.usecase.SyncReadingJournalUseCase
import nl.rhaydus.softcover.core.preferences.domain.repository.SettingsRepository

private const val OWNED_LIST_SLUG: String = "owned"

internal class RefreshLibraryUseCaseImpl(
    private val getUserIdUseCase: GetUserIdUseCase,
    private val booksRepository: BooksRepository,
    private val listsRepository: ListsRepository,
    private val settingsRepository: SettingsRepository,
    private val syncReadingJournalUseCase: SyncReadingJournalUseCase,
    private val applicationScope: ApplicationScope,
    private val dispatchers: AppDispatchers,
) : RefreshLibraryUseCase {
    override suspend operator fun invoke(
        scope: RefreshScope,
        journalSyncMode: JournalSyncMode,
    ): Result<Unit> = runCatchingLogged {
        val userId: Int = getUserIdUseCase().getOrThrow()

        withContext(dispatchers.io) {
            when (scope) {
                RefreshScope.All -> refreshAll(userId = userId)
                is RefreshScope.ByStatuses -> booksRepository.refreshUserBooks(
                    userId = userId,
                    statusFilter = scope.statuses,
                )
                is RefreshScope.ByList -> refreshSingleList(
                    userId = userId,
                    listId = scope.listId,
                )
            }
        }

        if (scope.coversReadBooks()) {
            settingsRepository.markAuthorDemographicsBackfilled()
            settingsRepository.markAuthorRolesBackfilled()
        }

        if (scope.coversEveryStatus()) settingsRepository.markReadDatesBackfilled()

        if (scope !is RefreshScope.ByList) refreshReadingJournalInBackground(mode = journalSyncMode)
    }

    // The pages-per-month stats read the journal from Room, so the fetch trails the refresh on the
    // application scope: the caller never waits on it and a failure only logs.
    private fun refreshReadingJournalInBackground(mode: JournalSyncMode) {
        applicationScope.scope.launch(dispatchers.io) {
            syncReadingJournalUseCase(mode = mode)
        }
    }

    // The reading stats need only the Read status, so any refresh that covers it completes the demographics backfill.
    private fun RefreshScope.coversReadBooks(): Boolean = when (this) {
        RefreshScope.All -> true
        is RefreshScope.ByStatuses -> UserBookStatus.READ in statuses
        is RefreshScope.ByList -> false
    }

    private fun RefreshScope.coversEveryStatus(): Boolean = when (this) {
        RefreshScope.All -> true
        is RefreshScope.ByStatuses -> statuses.containsAll(UserBookStatus.entries)
        is RefreshScope.ByList -> false
    }

    private suspend fun refreshAll(userId: Int) = coroutineScope {
        // Default to `true` on an empty read: never re-seed (and so never clobber the user's enabled
        // lists) on the strength of a preference we never saw. A read *failure* is a different matter —
        // it propagates to this use case's own `runCatchingLogged`, which is where it belongs.
        val seeded: Boolean = settingsRepository.listDefaultsSeeded.firstOrNull() ?: true

        val refreshDeferred = async {
            listsRepository.refreshUserLists(userId = userId)
        }

        val booksJob = launch {
            booksRepository.refreshUserBooks(userId = userId)
        }

        val refreshResult: ListsRefreshResult = refreshDeferred.await()
        val changedLists: List<BookList> = refreshResult.changedLists

        if (seeded.not()) {
            // Sourcing the owned list from changedLists (not the full set) is safe: seeding flips the
            // seeded flag and runs *before* the cache write below, so whenever it runs no prior refresh
            // has cached a list signature yet — every list is therefore stale and present in changedLists.
            val ownedListId: Int? = changedLists.firstOrNull { it.slug == OWNED_LIST_SLUG }?.id

            settingsRepository.seedEnabledListIds(ids = setOfNotNull(ownedListId))
        }

        booksJob.join()

        // forceNetwork = true, deliberately: the cache check inside hydrateReferencedBooks is
        // existence-only, not freshness-based, so consulting it would skip a book already cached by
        // id even when its own fields (rating, reviews, cover, page count) changed server-side
        // without a list-membership change. Serving a stale book is worse than spending the
        // requests. This is the largest term in the refresh's request count (ceil(B/200) +
        // ceil(E/200)); it is affordable because RateLimitInterceptor now paces the burst instead of
        // letting the API refuse it. The reduction to chase later is skipping the ids that
        // refreshUserBooks just cached in this same pass - those are provably fresh, so refetching
        // them is pure waste - rather than trading freshness away wholesale.
        booksRepository.hydrateReferencedBooks(
            bookIds = changedLists.flatMap { it.books.map(ListBook::bookId) },
            editionIds = changedLists.flatMap { it.books.map(ListBook::editionId) },
            forceNetwork = true,
        )

        listsRepository.syncBookListMetadata(serverListIds = refreshResult.serverListIds)
        listsRepository.cacheUserBookLists(lists = changedLists)

        booksRepository.deleteOrphanBooks()
    }

    private suspend fun refreshSingleList(
        userId: Int,
        listId: Int,
    ) {
        val fetched: List<BookList> = listsRepository.fetchUserLists(
            userId = userId,
            listIds = setOf(listId),
        )

        // forceNetwork = true: same freshness reasoning as refreshAll above.
        booksRepository.hydrateReferencedBooks(
            bookIds = fetched.flatMap { it.books.map(ListBook::bookId) },
            editionIds = fetched.flatMap { it.books.map(ListBook::editionId) },
            forceNetwork = true,
        )

        listsRepository.cacheUserBookLists(lists = fetched)
    }
}
