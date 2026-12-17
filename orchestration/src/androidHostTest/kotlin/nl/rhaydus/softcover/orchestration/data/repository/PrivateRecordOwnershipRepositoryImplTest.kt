package nl.rhaydus.softcover.orchestration.data.repository

import io.kotest.assertions.throwables.shouldThrow
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.orchestration.data.datasource.PrivateRecordOwnershipLocalDataSource
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class PrivateRecordOwnershipRepositoryImplTest {
    private lateinit var localDataSource: PrivateRecordOwnershipLocalDataSource
    private lateinit var repository: PrivateRecordOwnershipRepositoryImpl

    @BeforeEach
    fun setUp() {
        localDataSource = mockk(relaxed = true)
        repository = PrivateRecordOwnershipRepositoryImpl(localDataSource = localDataSource)
    }

    @Nested
    inner class ClaimLegacyRows {
        @Test
        fun `skips data source access for non-positive user ids`() = runTest {
            // ----- Arrange -----
            // (relaxed localDataSource)

            // ----- Act -----
            repository.claimLegacyRows(userId = 0)
            repository.claimLegacyRows(userId = -1)

            // ----- Assert -----
            coVerify(exactly = 0) { localDataSource.hasUnclaimedLegacyRows() }
            coVerify(exactly = 0) { localDataSource.claimLegacyRows(any()) }
        }

        @Test
        fun `skips claimLegacyRows when no unclaimed rows exist`() = runTest {
            // ----- Arrange -----
            coEvery {
                localDataSource.hasUnclaimedLegacyRows()
            } returns false

            // ----- Act -----
            repository.claimLegacyRows(userId = 42)

            // ----- Assert -----
            coVerify(exactly = 0) { localDataSource.claimLegacyRows(any()) }
        }

        @Test
        fun `claims unclaimed legacy rows for the given user id`() = runTest {
            // ----- Arrange -----
            coEvery {
                localDataSource.hasUnclaimedLegacyRows()
            } returns true

            // ----- Act -----
            repository.claimLegacyRows(userId = 42)

            // ----- Assert -----
            coVerify(exactly = 1) { localDataSource.claimLegacyRows(userId = 42) }
        }

        @Test
        fun `serializes concurrent calls so claiming runs only once`() = runTest {
            // ----- Arrange -----
            val checkStarted = CompletableDeferred<Unit>()
            val releaseCheck = CompletableDeferred<Unit>()
            var hasUnclaimed = true

            coEvery {
                localDataSource.hasUnclaimedLegacyRows()
            } coAnswers {
                checkStarted.complete(Unit)
                releaseCheck.await()
                hasUnclaimed
            }

            coEvery {
                localDataSource.claimLegacyRows(userId = any())
            } coAnswers {
                hasUnclaimed = false
            }

            // ----- Act -----
            val first = async { repository.claimLegacyRows(userId = 42) }
            checkStarted.await()

            val second = async { repository.claimLegacyRows(userId = 42) }
            releaseCheck.complete(Unit)

            awaitAll(
                first,
                second,
            )

            // ----- Assert -----
            coVerify(exactly = 1) { localDataSource.claimLegacyRows(userId = 42) }
        }

        @Test
        fun `propagates exception when the data source throws`() = runTest {
            // ----- Arrange -----
            val expectedError = RuntimeException("disk error")

            coEvery {
                localDataSource.hasUnclaimedLegacyRows()
            } throws expectedError

            // ----- Act & Assert -----
            shouldThrow<RuntimeException> {
                repository.claimLegacyRows(userId = 42)
            }
        }
    }
}
