package nl.rhaydus.softcover.feature.explore.domain.usecase

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import nl.rhaydus.common.AppLog
import nl.rhaydus.common.runCatchingLogged
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.lists.domain.usecase.ObserveOwnedBookIdsUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetBecauseYouReadGenreAsFlowUseCase
import nl.rhaydus.softcover.feature.explore.domain.model.BecauseYouReadRecommendation
import nl.rhaydus.softcover.feature.explore.domain.repository.ExploreRepository

// Matches the genre picker's design - enough choice for the "Because you read {genre}" rail
// without overwhelming a menu with every genre the user has ever read.
private const val GENRE_OPTIONS_LIMIT = 5

private const val GENRE_BOOKS_DISPLAY_LIMIT = 12

// Overfetches past [GENRE_BOOKS_DISPLAY_LIMIT] because owned books are excluded client-side after the
// fetch. 3x is a safety margin, not a measured figure.
private const val GENRE_BOOKS_PAGE_SIZE = GENRE_BOOKS_DISPLAY_LIMIT * 3

private const val GENRE_BOOKS_MAX_PAGES = 3

/**
 * "Because you read {genre}". The genre is [getBecauseYouReadGenreUseCase]'s persisted choice when one
 * exists, otherwise the first of the user's most-read genres from [booksRepository]'s local library
 * taggings, the same list offered as the picker's options, so the default is always one of them.
 * Deriving it locally rather than from profile stats keeps the rail off that slower network refresh.
 *
 * Owned books, shelved or listed ([observeOwnedBookIds]), are excluded client-side, and further genre
 * pages are fetched until enough unowned books are in hand. Reacting to [observeOwnedBookIds] drops a
 * book from an already-fetched rail as soon as the user shelves or lists it.
 * Emits null when no genre can be derived and none was chosen; the section hides rather than erroring.
 *
 * The final `combine` re-emits whenever any source ticks, owned-book flows included. On a cache miss,
 * [fetchRecommendation] first emits a `loading = true` placeholder carrying the new genre, so a tick during
 * the network fetch re-emits that placeholder instead of the previous genre's settled result, and the
 * first load shows the masked stand-in rail instead of popping in. A cached genre settles directly, with
 * no loading frame.
 */
class GetBecauseYouReadBooksUseCase(
    private val booksRepository: BooksRepository,
    private val observeOwnedBookIds: ObserveOwnedBookIdsUseCase,
    private val exploreRepository: ExploreRepository,
    private val getBecauseYouReadGenreUseCase: GetBecauseYouReadGenreAsFlowUseCase,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<BecauseYouReadRecommendation?> {
        val genreOptionsFlow = booksRepository.observeTopGenres(limit = GENRE_OPTIONS_LIMIT)

        val genreFlow = combine(
            genreOptionsFlow,
            getBecauseYouReadGenreUseCase(),
        ) { genreOptions, selectedGenre ->
            selectedGenre ?: genreOptions.firstOrNull()
        }
            .distinctUntilChanged()

        val recommendationFlow = genreFlow
            .flatMapLatest { genre -> fetchRecommendation(genre = genre) }

        return combine(
            recommendationFlow.flatMapLatest { recommendation -> recommendation.excludingOwnedBooks() },
            genreOptionsFlow,
        ) { recommendation, genreOptions ->
            recommendation?.copy(genreOptions = genreOptions)
        }
    }

    private fun fetchRecommendation(genre: String?): Flow<BecauseYouReadRecommendation?> {
        if (genre == null) return flowOf(null)

        return flow {
            if (exploreRepository.peekBooksByGenre(genre = genre) == null) {
                emit(
                    BecauseYouReadRecommendation(
                        genre = genre,
                        books = emptyList(),
                        loading = true,
                    ),
                )
            }

            val books = fetchUntilFilled(genre = genre)

            emit(
                BecauseYouReadRecommendation(
                    genre = genre,
                    books = books,
                ),
            )
        }
    }

    private suspend fun fetchUntilFilled(genre: String): List<Book> {
        var books = emptyList<Book>()
        var page = 0
        var exhausted = false

        while (exhausted.not() && page < GENRE_BOOKS_MAX_PAGES && hasEnoughUnowned(books = books).not()) {
            val pageBooks = fetchGenrePage(
                genre = genre,
                page = page,
            )

            books = (books + pageBooks.orEmpty()).distinctBy { it.id }
            exhausted = pageBooks == null || pageBooks.size < GENRE_BOOKS_PAGE_SIZE
            page++
        }

        return books
    }

    /** One page of [genre]'s books; null when the fetch failed, which ends the paging. */
    private suspend fun fetchGenrePage(
        genre: String,
        page: Int,
    ): List<Book>? = runCatchingLogged {
        exploreRepository.fetchBooksByGenre(
            genre = genre,
            limit = GENRE_BOOKS_PAGE_SIZE,
            offset = page * GENRE_BOOKS_PAGE_SIZE,
        )
    }
        .onFailure { error ->
            AppLog.e(
                error,
                "Failed to fetch because-you-read books for genre $genre",
            )
        }
        .getOrNull()

    private suspend fun hasEnoughUnowned(books: List<Book>): Boolean {
        if (books.size < GENRE_BOOKS_DISPLAY_LIMIT) return false

        val ownedBookIds = runCatchingLogged {
            observeOwnedBookIds(ids = books.map { it.id }).firstOrNull()
        }
            .getOrNull()
            .orEmpty()

        return books.count { it.id !in ownedBookIds } >= GENRE_BOOKS_DISPLAY_LIMIT
    }

    private fun BecauseYouReadRecommendation?.excludingOwnedBooks(): Flow<BecauseYouReadRecommendation?> {
        if (this == null || books.isEmpty()) return flowOf(this)

        return observeOwnedBookIds(ids = books.map { it.id }).map { ownedBookIds ->
            copy(
                books = books
                    .filterNot { book -> book.id in ownedBookIds }
                    .take(GENRE_BOOKS_DISPLAY_LIMIT),
            )
        }
    }
}
