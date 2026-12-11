package nl.rhaydus.softcover.core.profile.domain.usecase

import app.cash.turbine.test
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveProgressUpdatesUseCase
import nl.rhaydus.softcover.core.profile.domain.mapper.readRow
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.time.Clock
import kotlin.time.Instant

class ObserveReadingHistoryUseCaseTest {
    private val fixedClock: Clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-10-23T12:00:00Z")
    }

    private lateinit var booksRepository: BooksRepository
    private lateinit var observeProgressUpdatesUseCase: ObserveProgressUpdatesUseCase

    @BeforeEach
    fun setUp() {
        booksRepository = mockk()
        observeProgressUpdatesUseCase = mockk()

        every {
            observeProgressUpdatesUseCase()
        } returns flowOf(emptyList())
    }

    private fun TestScope.buildUseCase(): ObserveReadingHistoryUseCase {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)

        return ObserveReadingHistoryUseCase(
            observePageCreditInputsUseCase = ObservePageCreditInputsUseCase(
                observeProgressUpdatesUseCase = observeProgressUpdatesUseCase,
                booksRepository = booksRepository,
            ),
            appDispatchers = AppDispatchers(
                main = dispatcher,
                io = dispatcher,
                default = dispatcher,
            ),
            clock = fixedClock,
            timeZone = TimeZone.UTC,
        )
    }

    @Nested
    inner class Invoke {
        @Test
        fun `builds the history against the clocks current year`() = runTest {
            // ----- Arrange -----
            val books = listOf(
                readRow(
                    id = 1,
                    finishedAt = "2025-05-01",
                    pages = 10,
                ),
            )

            every {
                booksRepository.observeReadHistories()
            } returns flowOf(books)

            // ----- Act & Assert -----
            buildUseCase()().test {
                val history = awaitItem()
                history.booksByYear.map { it.year } shouldBe listOf(2025, 2026)
                history.pagesByMonth.all { it.year == 2026 } shouldBe true
                awaitComplete()
            }
        }

        @Test
        fun `skips an emission that yields an equal history`() = runTest {
            // ----- Arrange -----
            val books = listOf(readRow(
                id = 1,
                finishedAt = "2025-05-01",
            ),)

            every {
                booksRepository.observeReadHistories()
            } returns flowOf(
                books,
                books,
            )

            // ----- Act & Assert -----
            buildUseCase()().test {
                awaitItem().yearsRead shouldBe listOf(2025)
                awaitComplete()
            }
        }
    }
}
