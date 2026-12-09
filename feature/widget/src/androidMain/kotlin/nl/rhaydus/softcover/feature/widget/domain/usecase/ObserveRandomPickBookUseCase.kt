package nl.rhaydus.softcover.feature.widget.domain.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.model.BookListSummary
import nl.rhaydus.softcover.core.lists.domain.repository.ListsRepository
import nl.rhaydus.softcover.feature.widget.domain.model.RandomPickBook
import nl.rhaydus.softcover.feature.widget.domain.model.RandomPickSource

internal class ObserveRandomPickBookUseCase(
    private val booksRepository: BooksRepository,
    private val listsRepository: ListsRepository,
) {
    operator fun invoke(
        source: RandomPickSource,
        bookId: Int,
        lists: List<BookListSummary>,
    ): Flow<RandomPickBook?> = when (source) {
        RandomPickSource.WantToRead -> booksRepository
            .observeBooksByIds(ids = listOf(bookId))
            .map { books ->
                books.firstOrNull()?.let { book ->
                    RandomPickBook(
                        book = book,
                        listEdition = null,
                    )
                }
            }

        RandomPickSource.Owned -> lists.firstOrNull { it.isOwned }?.let { owned ->
            observeListPick(
                listId = owned.id,
                bookId = bookId,
            )
        } ?: flowOf(null)

        is RandomPickSource.UserList -> observeListPick(
            listId = source.listId,
            bookId = bookId,
        )
    }

    private fun observeListPick(
        listId: Int,
        bookId: Int,
    ): Flow<RandomPickBook?> = listsRepository
        .observeListBook(
            listId = listId,
            bookId = bookId,
        )
        .map { listBook ->
            listBook?.book?.let { book ->
                RandomPickBook(
                    book = book,
                    listEdition = listBook.shownEdition,
                )
            }
        }
}
