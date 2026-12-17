package nl.rhaydus.softcover.core.personal.data.repository

import app.cash.turbine.test
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateReadingSessionEntity
import nl.rhaydus.softcover.core.domain.exception.NoUserIdFoundException
import nl.rhaydus.softcover.core.identity.domain.repository.UserIdentityRepository
import nl.rhaydus.softcover.core.personal.data.datasource.ReadingSessionLocalDataSource
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

class ReadingSessionRepositoryImplTest {
    private lateinit var activeUserId: MutableStateFlow<Int?>
    private lateinit var userIdentityRepository: UserIdentityRepository
    private lateinit var localDataSource: ReadingSessionLocalDataSource
    private lateinit var repository: ReadingSessionRepositoryImpl

    @BeforeEach
    fun setUp() {
        activeUserId = MutableStateFlow(1)
        userIdentityRepository = mockk()

        every {
            userIdentityRepository.observeActiveUserId()
        } returns activeUserId

        coEvery {
            userIdentityRepository.requireActiveUserId()
        } answers { activeUserId.value ?: throw NoUserIdFoundException() }

        localDataSource = mockk(relaxed = true)

        repository = ReadingSessionRepositoryImpl(
            localDataSource = localDataSource,
            userIdentityRepository = userIdentityRepository,
        )
    }

    private fun buildEntity(
        id: Long = 1L,
        userId: Int = 1,
        bookId: Int = 10,
        startedAt: String = "2024-05-01T09:00:00Z",
        endedAt: String? = null,
        startPage: Int? = 100,
        endPage: Int? = null,
        startSeconds: Int? = null,
        endSeconds: Int? = null,
        pausedSeconds: Int = 0,
        lastPausedAt: String? = null,
    ) = PrivateReadingSessionEntity(
        id = id,
        userId = userId,
        bookId = bookId,
        startedAt = startedAt,
        endedAt = endedAt,
        startPage = startPage,
        endPage = endPage,
        startSeconds = startSeconds,
        endSeconds = endSeconds,
        pausedSeconds = pausedSeconds,
        lastPausedAt = lastPausedAt,
    )

    @Nested
    inner class ObserveByBookId {
        @Test
        fun `maps entities to domain models for the active user and emits empty when signed out`() = runTest {
            // ----- Arrange -----
            val entities = listOf(buildEntity(id = 1L), buildEntity(id = 2L))

            every {
                localDataSource.observeByBookId(
                    userId = 1,
                    bookId = 10,
                )
            } returns flowOf(entities)

            // ----- Act & Assert -----
            repository.observeByBookId(bookId = 10).test {
                val items = awaitItem()
                items.size shouldBe 2
                items[0].id shouldBe 1L
                items[1].id shouldBe 2L

                activeUserId.value = null
                awaitItem() shouldBe emptyList()
            }
        }
    }

    @Nested
    inner class ObserveActive {
        @Test
        fun `emits mapped domain session when active session exists and null when signed out`() = runTest {
            // ----- Arrange -----
            val entity = buildEntity(
                id = 5L,
                endedAt = null,
            )

            every {
                localDataSource.observeActive(userId = 1)
            } returns flowOf(entity)

            // ----- Act & Assert -----
            repository.observeActive().test {
                val item = awaitItem()
                item?.id shouldBe 5L
                item?.endedAt shouldBe null

                activeUserId.value = null
                awaitItem() shouldBe null
            }
        }
    }

    @Nested
    inner class Start {
        @Test
        fun `inserts entity with active userId and null endedAt and returns generated id`() = runTest {
            // ----- Arrange -----
            val entitySlot = slot<PrivateReadingSessionEntity>()

            coEvery {
                localDataSource.insert(capture(entitySlot))
            } returns 55L

            // ----- Act -----
            val result = repository.start(
                bookId = 10,
                startPage = 200,
                startSeconds = null,
            )

            // ----- Assert -----
            result shouldBe 55L
            entitySlot.captured.userId shouldBe 1
            entitySlot.captured.bookId shouldBe 10
            entitySlot.captured.endedAt shouldBe null
            entitySlot.captured.startPage shouldBe 200
        }

        @Test
        fun `throws NoUserIdFoundException when signed out`() = runTest {
            // ----- Arrange -----
            activeUserId.value = null

            // ----- Act & Assert -----
            shouldThrow<NoUserIdFoundException> {
                repository.start(
                    bookId = 10,
                    startPage = 200,
                    startSeconds = null,
                )
            }
        }
    }

    @Nested
    inner class Stop {
        @Test
        fun `sets endedAt on existing session when stopping`() = runTest {
            // ----- Arrange -----
            val existingEntity = buildEntity(
                id = 3L,
                endedAt = null,
            )

            val updatedEntitySlot = slot<PrivateReadingSessionEntity>()

            every {
                localDataSource.observeById(
                    userId = 1,
                    id = 3L,
                )
            } returns flowOf(existingEntity)

            coEvery {
                localDataSource.update(capture(updatedEntitySlot))
            } returns Unit

            // ----- Act -----
            repository.stop(
                id = 3L,
                endPage = 150,
                endSeconds = null,
            )

            // ----- Assert -----
            updatedEntitySlot.captured.endedAt shouldNotBe null
            updatedEntitySlot.captured.endPage shouldBe 150
        }

        @Test
        fun `does nothing when session not found`() = runTest {
            // ----- Arrange -----
            every {
                localDataSource.observeById(
                    userId = 1,
                    id = 999L,
                )
            } returns flowOf(null)

            // ----- Act -----
            repository.stop(
                id = 999L,
                endPage = null,
                endSeconds = null,
            )

            // ----- Assert -----
            coVerify(exactly = 0) {
                localDataSource.update(any())
            }
        }

        @Test
        fun `folds open pause into pausedSeconds and clears lastPausedAt`() = runTest {
            // ----- Arrange -----
            val knownPausedAt = (Clock.System.now() - 60.seconds).toString()

            val existingEntity = buildEntity(
                id = 4L,
                pausedSeconds = 100,
                lastPausedAt = knownPausedAt,
            )

            val updatedEntitySlot = slot<PrivateReadingSessionEntity>()

            every {
                localDataSource.observeById(
                    userId = 1,
                    id = 4L,
                )
            } returns flowOf(existingEntity)

            coEvery {
                localDataSource.update(capture(updatedEntitySlot))
            } returns Unit

            // ----- Act -----
            repository.stop(
                id = 4L,
                endPage = null,
                endSeconds = null,
            )

            // ----- Assert -----
            val captured = updatedEntitySlot.captured

            captured.lastPausedAt shouldBe null
            captured.endedAt shouldNotBe null
            (captured.pausedSeconds >= 160) shouldBe true
        }
    }

    @Nested
    inner class Pause {
        @Test
        fun `sets lastPausedAt when session is active and not yet paused`() = runTest {
            // ----- Arrange -----
            val existingEntity = buildEntity(
                id = 5L,
                endedAt = null,
                lastPausedAt = null,
            )

            val updatedEntitySlot = slot<PrivateReadingSessionEntity>()

            every {
                localDataSource.observeById(
                    userId = 1,
                    id = 5L,
                )
            } returns flowOf(existingEntity)

            coEvery {
                localDataSource.update(capture(updatedEntitySlot))
            } returns Unit

            // ----- Act -----
            repository.pause(id = 5L)

            // ----- Assert -----
            updatedEntitySlot.captured.lastPausedAt shouldNotBe null
        }

        @Test
        fun `does nothing when session is already paused`() = runTest {
            // ----- Arrange -----
            val existingEntity = buildEntity(
                id = 5L,
                endedAt = null,
                lastPausedAt = "2024-05-01T09:10:00Z",
            )

            every {
                localDataSource.observeById(
                    userId = 1,
                    id = 5L,
                )
            } returns flowOf(existingEntity)

            // ----- Act -----
            repository.pause(id = 5L)

            // ----- Assert -----
            coVerify(exactly = 0) { localDataSource.update(any()) }
        }

        @Test
        fun `does nothing when session is already ended`() = runTest {
            // ----- Arrange -----
            val existingEntity = buildEntity(
                id = 5L,
                endedAt = "2024-05-01T10:00:00Z",
                lastPausedAt = null,
            )

            every {
                localDataSource.observeById(
                    userId = 1,
                    id = 5L,
                )
            } returns flowOf(existingEntity)

            // ----- Act -----
            repository.pause(id = 5L)

            // ----- Assert -----
            coVerify(exactly = 0) { localDataSource.update(any()) }
        }

        @Test
        fun `does nothing when session not found`() = runTest {
            // ----- Arrange -----
            every {
                localDataSource.observeById(
                    userId = 1,
                    id = 99L,
                )
            } returns flowOf(null)

            // ----- Act -----
            repository.pause(id = 99L)

            // ----- Assert -----
            coVerify(exactly = 0) { localDataSource.update(any()) }
        }
    }

    @Nested
    inner class Resume {
        @Test
        fun `accumulates pausedSeconds and clears lastPausedAt`() = runTest {
            // ----- Arrange -----
            val knownPausedAt = (Clock.System.now() - 60.seconds).toString()

            val existingEntity = buildEntity(
                id = 6L,
                pausedSeconds = 50,
                lastPausedAt = knownPausedAt,
            )

            val updatedEntitySlot = slot<PrivateReadingSessionEntity>()

            every {
                localDataSource.observeById(
                    userId = 1,
                    id = 6L,
                )
            } returns flowOf(existingEntity)

            coEvery {
                localDataSource.update(capture(updatedEntitySlot))
            } returns Unit

            // ----- Act -----
            repository.resume(id = 6L)

            // ----- Assert -----
            val captured = updatedEntitySlot.captured

            captured.lastPausedAt shouldBe null
            (captured.pausedSeconds >= 110) shouldBe true
        }

        @Test
        fun `does nothing when session is not paused`() = runTest {
            // ----- Arrange -----
            val existingEntity = buildEntity(
                id = 6L,
                lastPausedAt = null,
            )

            every {
                localDataSource.observeById(
                    userId = 1,
                    id = 6L,
                )
            } returns flowOf(existingEntity)

            // ----- Act -----
            repository.resume(id = 6L)

            // ----- Assert -----
            coVerify(exactly = 0) { localDataSource.update(any()) }
        }

        @Test
        fun `does nothing when session not found`() = runTest {
            // ----- Arrange -----
            every {
                localDataSource.observeById(
                    userId = 1,
                    id = 99L,
                )
            } returns flowOf(null)

            // ----- Act -----
            repository.resume(id = 99L)

            // ----- Assert -----
            coVerify(exactly = 0) { localDataSource.update(any()) }
        }
    }

    @Nested
    inner class Delete {
        @Test
        fun `deletes only the active user's session`() = runTest {
            // ----- Arrange -----
            // (activeUserId defaults to 1)

            // ----- Act -----
            repository.delete(id = 77L)

            // ----- Assert -----
            coVerify {
                localDataSource.delete(
                    userId = 1,
                    id = 77L,
                )
            }
        }

        @Test
        fun `throws NoUserIdFoundException when signed out`() = runTest {
            // ----- Arrange -----
            activeUserId.value = null

            // ----- Act & Assert -----
            shouldThrow<NoUserIdFoundException> {
                repository.delete(id = 77L)
            }
        }
    }
}
