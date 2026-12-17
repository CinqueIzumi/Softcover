package nl.rhaydus.softcover.core.identity.data.repository

import app.cash.turbine.test
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.domain.exception.NoUserIdFoundException
import nl.rhaydus.softcover.core.preferences.domain.repository.SettingsRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class UserIdentityRepositoryImplTest {
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var repository: UserIdentityRepositoryImpl

    @BeforeEach
    fun setUp() {
        settingsRepository = mockk()
        repository = UserIdentityRepositoryImpl(settingsRepository = settingsRepository)
    }

    @Nested
    inner class ObserveUserId {
        @Test
        fun `forwards raw userId emissions from settingsRepository`() = runTest {
            // ----- Arrange -----
            val userIds = MutableStateFlow(-1)

            every {
                settingsRepository.getUserId()
            } returns userIds

            // ----- Act & Assert -----
            repository.observeUserId().test {
                awaitItem() shouldBe -1

                userIds.value = 0
                awaitItem() shouldBe 0

                userIds.value = 7
                awaitItem() shouldBe 7

                cancelAndIgnoreRemainingEvents()
            }
        }
    }

    @Nested
    inner class ObserveActiveUserId {
        @Test
        fun `maps non-positive ids to null, deduplicates, and switches between active users`() = runTest {
            // ----- Arrange -----
            val userIds = MutableStateFlow(-1)

            every {
                settingsRepository.getUserId()
            } returns userIds

            // ----- Act & Assert -----
            repository.observeActiveUserId().test {
                awaitItem().shouldBeNull()

                userIds.value = 0
                expectNoEvents()

                userIds.value = 1
                awaitItem() shouldBe 1

                userIds.value = -1
                awaitItem().shouldBeNull()

                userIds.value = 2
                awaitItem() shouldBe 2

                cancelAndIgnoreRemainingEvents()
            }
        }

        @Test
        fun `deduplicates consecutive identical active user ids`() = runTest {
            // ----- Arrange -----
            every {
                settingsRepository.getUserId()
            } returns flowOf(
                7,
                7,
                7,
            )

            // ----- Act & Assert -----
            repository.observeActiveUserId().test {
                awaitItem() shouldBe 7
                awaitComplete()
            }
        }
    }

    @Nested
    inner class GetActiveUserIdOrNull {
        @Test
        fun `returns positive userId`() = runTest {
            // ----- Arrange -----
            every {
                settingsRepository.getUserId()
            } returns flowOf(42)

            // ----- Act -----
            val result = repository.getActiveUserIdOrNull()

            // ----- Assert -----
            result shouldBe 42
        }

        @Test
        fun `returns null for -1`() = runTest {
            // ----- Arrange -----
            every {
                settingsRepository.getUserId()
            } returns flowOf(-1)

            // ----- Act -----
            val result = repository.getActiveUserIdOrNull()

            // ----- Assert -----
            result.shouldBeNull()
        }

        @Test
        fun `returns null for 0`() = runTest {
            // ----- Arrange -----
            every {
                settingsRepository.getUserId()
            } returns flowOf(0)

            // ----- Act -----
            val result = repository.getActiveUserIdOrNull()

            // ----- Assert -----
            result.shouldBeNull()
        }

        @Test
        fun `returns null when flow is empty`() = runTest {
            // ----- Arrange -----
            every {
                settingsRepository.getUserId()
            } returns emptyFlow()

            // ----- Act -----
            val result = repository.getActiveUserIdOrNull()

            // ----- Assert -----
            result.shouldBeNull()
        }
    }

    @Nested
    inner class RequireActiveUserId {
        @Test
        fun `returns positive userId`() = runTest {
            // ----- Arrange -----
            every {
                settingsRepository.getUserId()
            } returns flowOf(9)

            // ----- Act -----
            val result = repository.requireActiveUserId()

            // ----- Assert -----
            result shouldBe 9
        }

        @Test
        fun `throws NoUserIdFoundException for -1`() = runTest {
            // ----- Arrange -----
            every {
                settingsRepository.getUserId()
            } returns flowOf(-1)

            // ----- Act & Assert -----
            shouldThrow<NoUserIdFoundException> {
                repository.requireActiveUserId()
            }
        }

        @Test
        fun `throws NoUserIdFoundException for 0`() = runTest {
            // ----- Arrange -----
            every {
                settingsRepository.getUserId()
            } returns flowOf(0)

            // ----- Act & Assert -----
            shouldThrow<NoUserIdFoundException> {
                repository.requireActiveUserId()
            }
        }

        @Test
        fun `throws NoUserIdFoundException when flow is empty`() = runTest {
            // ----- Arrange -----
            every {
                settingsRepository.getUserId()
            } returns emptyFlow()

            // ----- Act & Assert -----
            shouldThrow<NoUserIdFoundException> {
                repository.requireActiveUserId()
            }
        }
    }
}
