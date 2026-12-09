package nl.rhaydus.softcover.feature.widget.domain.usecase

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookEdition
import nl.rhaydus.softcover.core.domain.model.BookListSummary
import nl.rhaydus.softcover.core.domain.model.ListBook
import nl.rhaydus.softcover.core.lists.domain.repository.ListsRepository
import nl.rhaydus.softcover.feature.widget.domain.model.RandomPickBook
import nl.rhaydus.softcover.feature.widget.domain.model.RandomPickSource
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ObserveRandomPickBookUseCaseTest {
    private val booksRepository = mockk<BooksRepository>()
    private val listsRepository = mockk<ListsRepository>()

    private val useCase = ObserveRandomPickBookUseCase(
        booksRepository = booksRepository,
        listsRepository = listsRepository,
    )

    private val book = mockk<Book>()
    private val shownEdition = mockk<BookEdition>()

    private fun list(
        id: Int,
        slug: String,
    ): BookListSummary = BookListSummary(
        id = id,
        name = "List $id",
        slug = slug,
        ranked = false,
        bookCount = 1,
    )

    private fun stubListBook(listId: Int) {
        every {
            listsRepository.observeListBook(
                listId = listId,
                bookId = 7,
            )
        } returns flowOf(
            ListBook(
                listBookId = 1,
                listId = listId,
                bookId = 7,
                editionId = 70,
                book = book,
                shownEdition = shownEdition,
            ),
        )
    }

    @Nested
    inner class Invoke {
        @Test
        fun `want to read reads the book without a list edition`() = runTest {
            // ----- Arrange -----
            every {
                booksRepository.observeBooksByIds(ids = listOf(7))
            } returns flowOf(listOf(book))

            // ----- Act -----
            val result = useCase(
                source = RandomPickSource.WantToRead,
                bookId = 7,
                lists = emptyList(),
            ).first()

            // ----- Assert -----
            result shouldBe RandomPickBook(
                book = book,
                listEdition = null,
            )
        }

        @Test
        fun `owned reads the entry on the owned list with its shown edition`() = runTest {
            // ----- Arrange -----
            stubListBook(listId = 2)

            // ----- Act -----
            val result = useCase(
                source = RandomPickSource.Owned,
                bookId = 7,
                lists = listOf(
                    list(
                        id = 1,
                        slug = "favourites",
                    ),
                    list(
                        id = 2,
                        slug = "owned",
                    ),
                ),
            ).first()

            // ----- Assert -----
            result shouldBe RandomPickBook(
                book = book,
                listEdition = shownEdition,
            )
        }

        @Test
        fun `owned without an owned list gives no pick`() = runTest {
            // ----- Arrange -----
            val lists = listOf(
                list(
                    id = 1,
                    slug = "favourites",
                ),
            )

            // ----- Act -----
            val result = useCase(
                source = RandomPickSource.Owned,
                bookId = 7,
                lists = lists,
            ).first()

            // ----- Assert -----
            result.shouldBeNull()

            verify(exactly = 0) {
                listsRepository.observeListBook(
                    listId = any(),
                    bookId = any(),
                )
            }
        }

        @Test
        fun `a user list reads the entry on that list`() = runTest {
            // ----- Arrange -----
            stubListBook(listId = 5)

            // ----- Act -----
            val result = useCase(
                source = RandomPickSource.UserList(listId = 5),
                bookId = 7,
                lists = emptyList(),
            ).first()

            // ----- Assert -----
            result shouldBe RandomPickBook(
                book = book,
                listEdition = shownEdition,
            )
        }

        @Test
        fun `an entry that is no longer stored gives no pick`() = runTest {
            // ----- Arrange -----
            every {
                listsRepository.observeListBook(
                    listId = 5,
                    bookId = 7,
                )
            } returns flowOf(null)

            // ----- Act -----
            val result = useCase(
                source = RandomPickSource.UserList(listId = 5),
                bookId = 7,
                lists = emptyList(),
            ).first()

            // ----- Assert -----
            result.shouldBeNull()
        }
    }
}
