package nl.rhaydus.softcover.core.connectivity.domain.usecase

import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.connectivity.data.store.PendingListWriteStore
import nl.rhaydus.softcover.core.connectivity.data.store.PendingQuoteWriteStore
import nl.rhaydus.softcover.core.connectivity.data.store.PendingUserBookWriteStore
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class GetUnsyncedWriteCountUseCaseImplTest {
    private lateinit var userBookWriteStore: PendingUserBookWriteStore
    private lateinit var listWriteStore: PendingListWriteStore
    private lateinit var quoteWriteStore: PendingQuoteWriteStore
    private lateinit var useCase: GetUnsyncedWriteCountUseCaseImpl

    @BeforeEach
    fun setUp() {
        userBookWriteStore = mockk()
        listWriteStore = mockk()
        quoteWriteStore = mockk()

        useCase = GetUnsyncedWriteCountUseCaseImpl(
            userBookWriteStore = userBookWriteStore,
            listWriteStore = listWriteStore,
            quoteWriteStore = quoteWriteStore,
        )
    }

    @Nested
    inner class Invoke {
        @Test
        fun `adds up the writes queued for books, lists and quotes`() = runTest {
            // ----- Arrange -----
            coEvery {
                userBookWriteStore.count()
            } returns 2

            coEvery {
                listWriteStore.count()
            } returns 3

            coEvery {
                quoteWriteStore.count()
            } returns 4

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result shouldBe Result.success(9)
        }

        @Test
        fun `fails when a queue cannot be read`() = runTest {
            // ----- Arrange -----
            val error = IllegalStateException("database closed")

            coEvery {
                userBookWriteStore.count()
            } returns 2

            coEvery {
                listWriteStore.count()
            } throws error

            coEvery {
                quoteWriteStore.count()
            } returns 4

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result shouldBe Result.failure(error)
        }
    }
}
