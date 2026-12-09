package nl.rhaydus.softcover.feature.explore.domain.usecase

import app.cash.turbine.test
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveBooksByIdsUseCase
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.lists.domain.usecase.ObserveOwnedBookIdsUseCase
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ObserveLibraryCopiesUseCaseTest {
    private lateinit var ownedBookIds: MutableStateFlow<Set<Int>>
    private lateinit var observeOwnedBookIds: ObserveOwnedBookIdsUseCase
    private lateinit var observeBooksByIds: ObserveBooksByIdsUseCase
    private lateinit var useCase: ObserveLibraryCopiesUseCase

    private val libraryCopies = mutableMapOf<Int, Book>()

    @BeforeEach
    fun setUp() {
        ownedBookIds = MutableStateFlow(emptySet())
        observeOwnedBookIds = mockk()
        observeBooksByIds = mockk()

        every {
            observeOwnedBookIds(ids = any())
        } answers {
            val ids = firstArg<Collection<Int>>().toSet()

            ownedBookIds.map { owned -> owned intersect ids }
        }

        every {
            observeBooksByIds(ids = any())
        } answers {
            val ids = firstArg<List<Int>>()

            flowOf(ids.mapNotNull { id -> libraryCopies[id] })
        }

        useCase = ObserveLibraryCopiesUseCase(
            observeOwnedBookIds = observeOwnedBookIds,
            observeBooksByIds = observeBooksByIds,
        )
    }

    private fun stubBook(id: Int): Book = mockk {
        every {
            this@mockk.id
        } returns id
    }

    @Nested
    inner class Invoke {
        @Test
        fun `swaps in the library copy and keeps the fetched order`() = runTest {
            // ----- Arrange -----
            val fetchedOwned = stubBook(id = 1)
            val fetchedOther = stubBook(id = 2)
            val libraryCopy = stubBook(id = 1)

            libraryCopies[1] = libraryCopy
            ownedBookIds.value = setOf(1)

            // ----- Act -----
            val result = useCase(books = listOf(fetchedOther, fetchedOwned)).first()

            // ----- Assert -----
            result shouldBe listOf(fetchedOther, libraryCopy)
        }

        @Test
        fun `loads only the fetched books the user owns`() = runTest {
            // ----- Arrange -----
            ownedBookIds.value = setOf(1, 50)

            // ----- Act -----
            useCase(books = listOf(stubBook(id = 1), stubBook(id = 2))).first()

            // ----- Assert -----
            verify {
                observeBooksByIds(ids = listOf(1))
            }
        }

        @Test
        fun `keeps a cached book the user does not own as fetched`() = runTest {
            // ----- Arrange -----
            val fetched = stubBook(id = 2)

            libraryCopies[2] = stubBook(id = 2)

            // ----- Act -----
            val result = useCase(books = listOf(fetched)).first()

            // ----- Assert -----
            result shouldBe listOf(fetched)
        }

        @Test
        fun `swaps in the library copy once the book is shelved`() = runTest {
            // ----- Arrange -----
            val fetched = stubBook(id = 3)
            val libraryCopy = stubBook(id = 3)

            libraryCopies[3] = libraryCopy

            useCase(books = listOf(fetched)).test {
                awaitItem() shouldBe listOf(fetched)

                // ----- Act -----
                ownedBookIds.value = setOf(3)

                // ----- Assert -----
                awaitItem() shouldBe listOf(libraryCopy)
            }
        }

        @Test
        fun `emits an empty list without querying when nothing was fetched`() = runTest {
            // ----- Arrange -----
            ownedBookIds.value = setOf(1)

            // ----- Act -----
            val result = useCase(books = emptyList()).first()

            // ----- Assert -----
            result shouldBe emptyList()

            verify(exactly = 0) {
                observeOwnedBookIds(ids = any())
            }
        }
    }
}
