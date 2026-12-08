package nl.rhaydus.softcover.core.personal.domain.usecase

import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import nl.rhaydus.softcover.core.domain.model.JournalSyncMode
import nl.rhaydus.softcover.core.personal.domain.model.ReadingJournalEntry
import nl.rhaydus.softcover.core.personal.domain.repository.ReadingJournalHistoryRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ReadingJournalHistoryUseCasesTest {
    private lateinit var repository: ReadingJournalHistoryRepository

    @BeforeEach
    fun setUp() {
        repository = mockk()
    }

    @Nested
    inner class ObserveUseCase {
        @Test
        fun `emits the repository entries for the book`() = runTest {
            // ----- Arrange -----
            val entries = listOf(
                ReadingJournalEntry(
                    date = LocalDate(
                        2024,
                        10,
                        5,
                    ),
                    pages = 10,
                    seconds = null,
                ),
            )

            every {
                repository.observeReadingJournalHistory(bookId = 3)
            } returns flowOf(entries)

            val useCase = ObserveReadingJournalHistoryUseCase(repository = repository)

            // ----- Act -----
            val result = useCase(bookId = 3).first()

            // ----- Assert -----
            result shouldBe entries
        }
    }

    @Nested
    inner class SyncUseCase {
        @Test
        fun `returns success after syncing in the given mode`() = runTest {
            // ----- Arrange -----
            coEvery {
                repository.syncReadingJournal(mode = JournalSyncMode.Full)
            } returns Unit

            val useCase = SyncReadingJournalUseCase(repository = repository)

            // ----- Act -----
            val result = useCase(mode = JournalSyncMode.Full)

            // ----- Assert -----
            result.isSuccess shouldBe true

            coVerify(exactly = 1) {
                repository.syncReadingJournal(mode = JournalSyncMode.Full)
            }
        }

        @Test
        fun `surfaces a sync failure as Result failure`() = runTest {
            // ----- Arrange -----
            val error = RuntimeException("offline")

            coEvery {
                repository.syncReadingJournal(mode = JournalSyncMode.Full)
            } throws error

            val useCase = SyncReadingJournalUseCase(repository = repository)

            // ----- Act -----
            val result = useCase(mode = JournalSyncMode.Full)

            // ----- Assert -----
            result.exceptionOrNull() shouldBe error
        }
    }
}
