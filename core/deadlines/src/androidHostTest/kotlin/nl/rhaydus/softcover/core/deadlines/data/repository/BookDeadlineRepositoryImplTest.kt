package nl.rhaydus.softcover.core.deadlines.data.repository

import app.cash.turbine.test
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookDeadlineEntity
import nl.rhaydus.softcover.core.deadlines.data.datasource.BookDeadlineLocalDataSource
import nl.rhaydus.softcover.core.domain.exception.NoUserIdFoundException
import nl.rhaydus.softcover.core.domain.model.DeadlineUnit
import nl.rhaydus.softcover.core.identity.domain.repository.UserIdentityRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class BookDeadlineRepositoryImplTest {
    private lateinit var activeUserId: MutableStateFlow<Int?>
    private lateinit var userIdentityRepository: UserIdentityRepository
    private lateinit var localDataSource: BookDeadlineLocalDataSource
    private lateinit var repository: BookDeadlineRepositoryImpl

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

        repository = BookDeadlineRepositoryImpl(
            localDataSource = localDataSource,
            userIdentityRepository = userIdentityRepository,
        )
    }

    private fun buildEntity(
        userId: Int = 1,
        bookId: Int = 1,
        deadlineDate: String = "2026-05-01",
        setAt: String = "2026-04-01",
        initialPerDay: Float = 10f,
        unit: String = "PAGES",
    ) = PrivateBookDeadlineEntity(
        userId = userId,
        bookId = bookId,
        deadlineDate = deadlineDate,
        setAt = setAt,
        initialPerDay = initialPerDay,
        unit = unit,
    )

    @Nested
    inner class Observe {
        @Test
        fun `returns mapped domain object when data source emits an entity`() = runTest {
            // ----- Arrange -----
            val entity = buildEntity(
                userId = 1,
                bookId = 42,
                deadlineDate = "2026-07-10",
                setAt = "2026-04-01",
                initialPerDay = 8f,
            )

            every {
                localDataSource.observe(
                    userId = 1,
                    bookId = 42,
                )
            } returns flowOf(entity)

            // ----- Act & Assert -----
            repository.observe(bookId = 42).test {
                val item = awaitItem()
                item.shouldNotBeNull().bookId shouldBe 42

                item.deadlineDate shouldBe LocalDate(
                    2026,
                    7,
                    10,
                )

                item.initialPerDay shouldBe 8f
                cancelAndIgnoreRemainingEvents()
            }
        }

        @Test
        fun `returns null when data source emits null`() = runTest {
            // ----- Arrange -----
            every {
                localDataSource.observe(
                    userId = 1,
                    bookId = 5,
                )
            } returns flowOf(null)

            // ----- Act & Assert -----
            repository.observe(bookId = 5).test {
                awaitItem() shouldBe null
                cancelAndIgnoreRemainingEvents()
            }
        }

        @Test
        fun `isolates deadlines per user and emits null when signed out`() = runTest {
            // ----- Arrange -----
            every {
                localDataSource.observe(
                    userId = 1,
                    bookId = 42,
                )
            } returns flowOf(
                buildEntity(
                    userId = 1,
                    bookId = 42,
                    initialPerDay = 8f,
                ),
            )

            every {
                localDataSource.observe(
                    userId = 2,
                    bookId = 42,
                )
            } returns flowOf(
                buildEntity(
                    userId = 2,
                    bookId = 42,
                    initialPerDay = 15f,
                ),
            )

            // ----- Act & Assert -----
            repository.observe(bookId = 42).test {
                awaitItem().shouldNotBeNull().initialPerDay shouldBe 8f

                activeUserId.value = null
                awaitItem() shouldBe null

                activeUserId.value = 2
                awaitItem().shouldNotBeNull().initialPerDay shouldBe 15f

                activeUserId.value = 1
                awaitItem().shouldNotBeNull().initialPerDay shouldBe 8f
            }
        }
    }

    @Nested
    inner class ObserveAll {
        @Test
        fun `returns list of mapped domain objects for the active user and empty when signed out`() = runTest {
            // ----- Arrange -----
            val entity1 = buildEntity(
                userId = 1,
                bookId = 1,
                deadlineDate = "2026-05-01",
                setAt = "2026-04-01",
                initialPerDay = 10f,
            )

            val entity2 = buildEntity(
                userId = 1,
                bookId = 2,
                deadlineDate = "2026-06-15",
                setAt = "2026-04-10",
                initialPerDay = 5f,
            )

            every {
                localDataSource.observeAll(userId = 1)
            } returns flowOf(listOf(entity1, entity2))

            // ----- Act & Assert -----
            repository.observeAll().test {
                val items = awaitItem()
                items.size shouldBe 2
                items[0].bookId shouldBe 1
                items[1].bookId shouldBe 2

                activeUserId.value = null
                awaitItem() shouldBe emptyList()
            }
        }
    }

    @Nested
    inner class SetDeadline {
        @Test
        fun `upserts entity with correct initialPerDay for future deadline`() = runTest {
            // ----- Arrange -----
            val today = LocalDate(
                2026,
                4,
                20,
            )

            val deadlineDate = LocalDate(
                2026,
                5,
                20,
            )

            val entitySlot = slot<PrivateBookDeadlineEntity>()

            coEvery {
                localDataSource.upsert(entity = capture(entitySlot))
            } returns Unit

            // ----- Act -----
            repository.setDeadline(
                bookId = 1,
                deadlineDate = deadlineDate,
                current = 0,
                total = 300,
                unit = DeadlineUnit.PAGES,
                today = today,
            )

            // ----- Assert -----
            entitySlot.captured.userId shouldBe 1
            entitySlot.captured.initialPerDay shouldBe 10f
            entitySlot.captured.bookId shouldBe 1
            entitySlot.captured.deadlineDate shouldBe "2026-05-20"
            entitySlot.captured.setAt shouldBe "2026-04-20"
        }

        @Test
        fun `initialPerDay equals remaining when deadlineDate equals today`() = runTest {
            // ----- Arrange -----
            val today = LocalDate(
                2026,
                4,
                20,
            )

            val entitySlot = slot<PrivateBookDeadlineEntity>()

            coEvery {
                localDataSource.upsert(entity = capture(entitySlot))
            } returns Unit

            // ----- Act -----
            repository.setDeadline(
                bookId = 3,
                deadlineDate = today,
                current = 100,
                total = 300,
                unit = DeadlineUnit.PAGES,
                today = today,
            )

            // ----- Assert -----
            entitySlot.captured.initialPerDay shouldBe 200f
        }

        @Test
        fun `initialPerDay equals remaining when deadline is in the past`() = runTest {
            // ----- Arrange -----
            val today = LocalDate(
                2026,
                4,
                20,
            )

            val deadlineDate = LocalDate(
                2026,
                4,
                19,
            )

            val entitySlot = slot<PrivateBookDeadlineEntity>()

            coEvery {
                localDataSource.upsert(entity = capture(entitySlot))
            } returns Unit

            // ----- Act -----
            repository.setDeadline(
                bookId = 4,
                deadlineDate = deadlineDate,
                current = 50,
                total = 200,
                unit = DeadlineUnit.PAGES,
                today = today,
            )

            // ----- Assert -----
            entitySlot.captured.initialPerDay shouldBe 150f
        }

        @Test
        fun `remaining clamps to zero when current exceeds total`() = runTest {
            // ----- Arrange -----
            val today = LocalDate(
                2026,
                4,
                20,
            )

            val deadlineDate = LocalDate(
                2026,
                5,
                20,
            )

            val entitySlot = slot<PrivateBookDeadlineEntity>()

            coEvery {
                localDataSource.upsert(entity = capture(entitySlot))
            } returns Unit

            // ----- Act -----
            repository.setDeadline(
                bookId = 5,
                deadlineDate = deadlineDate,
                current = 400,
                total = 300,
                unit = DeadlineUnit.PAGES,
                today = today,
            )

            // ----- Assert -----
            entitySlot.captured.initialPerDay shouldBe 0f
        }

        @Test
        fun `throws NoUserIdFoundException when signed out`() = runTest {
            // ----- Arrange -----
            activeUserId.value = null

            // ----- Act & Assert -----
            shouldThrow<NoUserIdFoundException> {
                repository.setDeadline(
                    bookId = 5,
                    deadlineDate = LocalDate(
                        2026,
                        5,
                        20,
                    ),
                    current = 0,
                    total = 100,
                    unit = DeadlineUnit.PAGES,
                    today = LocalDate(
                        2026,
                        4,
                        20,
                    ),
                )
            }
        }
    }

    @Nested
    inner class ClearDeadline {
        @Test
        fun `deletes the active user's deadline`() = runTest {
            // ----- Arrange -----
            // (activeUserId defaults to 1)

            // ----- Act -----
            repository.clearDeadline(bookId = 7)

            // ----- Assert -----
            coVerify {
                localDataSource.delete(
                    userId = 1,
                    bookId = 7,
                )
            }
        }

        @Test
        fun `throws NoUserIdFoundException when signed out`() = runTest {
            // ----- Arrange -----
            activeUserId.value = null

            // ----- Act & Assert -----
            shouldThrow<NoUserIdFoundException> {
                repository.clearDeadline(bookId = 7)
            }
        }
    }
}
