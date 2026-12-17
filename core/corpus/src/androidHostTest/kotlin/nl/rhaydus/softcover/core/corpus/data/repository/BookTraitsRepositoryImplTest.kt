package nl.rhaydus.softcover.core.corpus.data.repository

import app.cash.turbine.test
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.corpus.data.datasource.BookTraitsLocalDataSource
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookTraitsEntity
import nl.rhaydus.softcover.core.domain.exception.NoUserIdFoundException
import nl.rhaydus.softcover.core.domain.model.BookTraits
import nl.rhaydus.softcover.core.domain.model.Pace
import nl.rhaydus.softcover.core.identity.domain.repository.UserIdentityRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.time.Clock
import kotlin.time.Instant

class BookTraitsRepositoryImplTest {
    private class FakeDataSource : BookTraitsLocalDataSource {
        val rows = MutableStateFlow<Map<Pair<Int, Int>, PrivateBookTraitsEntity>>(emptyMap())

        override fun observe(
            userId: Int,
            bookId: Int,
        ): Flow<PrivateBookTraitsEntity?> = rows.map { it[userId to bookId] }

        override fun observeAll(userId: Int): Flow<List<PrivateBookTraitsEntity>> =
            rows.map { all -> all.values.filter { it.userId == userId } }

        override suspend fun get(
            userId: Int,
            bookId: Int,
        ): PrivateBookTraitsEntity? = rows.value[userId to bookId]

        override suspend fun upsert(entity: PrivateBookTraitsEntity) {
            rows.value = rows.value + ((entity.userId to entity.bookId) to entity)
        }

        override suspend fun delete(
            userId: Int,
            bookId: Int,
        ) {
            rows.value = rows.value - (userId to bookId)
        }
    }

    private class FixedClock(private val millis: Long) : Clock {
        override fun now(): Instant = Instant.fromEpochMilliseconds(millis)
    }

    private lateinit var activeUserId: MutableStateFlow<Int?>
    private lateinit var userIdentityRepository: UserIdentityRepository
    private lateinit var dataSource: FakeDataSource
    private lateinit var repository: BookTraitsRepositoryImpl

    @BeforeEach
    fun setUp() {
        activeUserId = MutableStateFlow(1)
        userIdentityRepository = mockk()

        every {
            userIdentityRepository.observeActiveUserId()
        } returns activeUserId

        coEvery {
            userIdentityRepository.getActiveUserIdOrNull()
        } answers { activeUserId.value }

        coEvery {
            userIdentityRepository.requireActiveUserId()
        } answers { activeUserId.value ?: throw NoUserIdFoundException() }

        dataSource = FakeDataSource()

        repository = BookTraitsRepositoryImpl(
            localDataSource = dataSource,
            userIdentityRepository = userIdentityRepository,
            clock = FixedClock(millis = 123_456L),
        )
    }

    @Nested
    inner class Observe {
        @Test
        fun `emits empty traits for the book when no row exists`() = runTest {
            // ----- Arrange -----
            // ----- Act & Assert -----
            repository.observe(bookId = 9).test {
                awaitItem() shouldBe BookTraits(bookId = 9)
            }
        }

        @Test
        fun `re-emits after a save and isolates per user and sign-out`() = runTest {
            // ----- Arrange -----
            val userOneTraits = BookTraits(
                bookId = 9,
                pace = Pace.FAST,
            )

            // ----- Act & Assert -----
            repository.observe(bookId = 9).test {
                awaitItem() shouldBe BookTraits(bookId = 9)

                repository.save(traits = userOneTraits)
                awaitItem() shouldBe userOneTraits

                activeUserId.value = null
                awaitItem() shouldBe BookTraits(bookId = 9)

                activeUserId.value = 2
                awaitItem() shouldBe BookTraits(bookId = 9)

                activeUserId.value = 1
                awaitItem() shouldBe userOneTraits
            }
        }
    }

    @Nested
    inner class ObserveAll {
        @Test
        fun `emits an empty map while nothing is stored`() = runTest {
            // ----- Arrange -----
            // ----- Act & Assert -----
            repository.observeAll().test {
                awaitItem() shouldBe emptyMap()
            }
        }

        @Test
        fun `keys the stored traits by book id and re-emits after a save`() = runTest {
            // ----- Arrange -----
            val first = BookTraits(
                bookId = 4,
                pace = Pace.FAST,
            )

            val second = BookTraits(
                bookId = 8,
                pace = Pace.SLOW,
            )

            // ----- Act & Assert -----
            repository.observeAll().test {
                awaitItem() shouldBe emptyMap()

                repository.save(traits = first)
                awaitItem() shouldBe mapOf(4 to first)

                repository.save(traits = second)

                awaitItem() shouldBe mapOf(
                    4 to first,
                    8 to second,
                )
            }
        }
    }

    @Nested
    inner class Save {
        @Test
        fun `stores non-empty traits so a later get returns them stamped with the clock time`() = runTest {
            // ----- Arrange -----
            val traits = BookTraits(
                bookId = 9,
                pace = Pace.SLOW,
                plotCharacterBalance = 20,
            )

            // ----- Act -----
            repository.save(traits = traits)

            // ----- Assert -----
            repository.get(bookId = 9) shouldBe traits
            dataSource.rows.value[1 to 9].shouldNotBeNull().updatedAt shouldBe 123_456L
        }

        @Test
        fun `saving empty traits removes only the active user's row`() = runTest {
            // ----- Arrange -----
            val otherUserTraits = PrivateBookTraitsEntity(
                userId = 2,
                bookId = 9,
                pace = "fast",
                updatedAt = 1L,
            )

            dataSource.upsert(otherUserTraits)

            repository.save(
                traits = BookTraits(
                    bookId = 9,
                    pace = Pace.SLOW,
                ),
            )

            // ----- Act -----
            repository.save(traits = BookTraits(bookId = 9))

            // ----- Assert -----
            repository.get(bookId = 9) shouldBe BookTraits(bookId = 9)
            dataSource.rows.value.containsKey(1 to 9) shouldBe false
            dataSource.rows.value[2 to 9] shouldBe otherUserTraits
        }

        @Test
        fun `throws NoUserIdFoundException when signed out`() = runTest {
            // ----- Arrange -----
            activeUserId.value = null

            // ----- Act & Assert -----
            shouldThrow<NoUserIdFoundException> {
                repository.save(
                    traits = BookTraits(
                        bookId = 9,
                        pace = Pace.FAST,
                    ),
                )
            }
        }
    }
}
