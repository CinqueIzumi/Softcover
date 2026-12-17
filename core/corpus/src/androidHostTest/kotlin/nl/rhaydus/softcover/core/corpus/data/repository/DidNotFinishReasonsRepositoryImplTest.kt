package nl.rhaydus.softcover.core.corpus.data.repository

import app.cash.turbine.test
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.corpus.data.datasource.DidNotFinishReasonsLocalDataSource
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateDidNotFinishReasonsEntity
import nl.rhaydus.softcover.core.domain.exception.NoUserIdFoundException
import nl.rhaydus.softcover.core.domain.model.DidNotFinishReason
import nl.rhaydus.softcover.core.domain.model.DidNotFinishReasons
import nl.rhaydus.softcover.core.identity.domain.repository.UserIdentityRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.time.Clock
import kotlin.time.Instant

class DidNotFinishReasonsRepositoryImplTest {
    private class FakeDataSource : DidNotFinishReasonsLocalDataSource {
        val rows = MutableStateFlow<Map<Pair<Int, Int>, PrivateDidNotFinishReasonsEntity>>(emptyMap())

        override fun observeAll(userId: Int): Flow<List<PrivateDidNotFinishReasonsEntity>> =
            rows.map { all -> all.values.filter { it.userId == userId } }

        override fun observe(
            userId: Int,
            bookId: Int,
        ): Flow<PrivateDidNotFinishReasonsEntity?> = rows.map { it[userId to bookId] }

        override suspend fun get(
            userId: Int,
            bookId: Int,
        ): PrivateDidNotFinishReasonsEntity? = rows.value[userId to bookId]

        override suspend fun upsert(entity: PrivateDidNotFinishReasonsEntity) {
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
    private lateinit var repository: DidNotFinishReasonsRepositoryImpl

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

        repository = DidNotFinishReasonsRepositoryImpl(
            localDataSource = dataSource,
            userIdentityRepository = userIdentityRepository,
            clock = FixedClock(millis = 123_456L),
        )
    }

    @Nested
    inner class ObserveAll {
        @Test
        fun `keys the stored reasons by book id for the active user only`() = runTest {
            // ----- Arrange -----
            dataSource.upsert(
                entity = PrivateDidNotFinishReasonsEntity(
                    userId = 2,
                    bookId = 99,
                    notTheRightTime = true,
                    notMyKindOfWriting = false,
                    tooSlow = false,
                    lostInterest = false,
                    unwantedContent = false,
                    ownWords = null,
                    updatedAt = 1L,
                ),
            )

            repository.save(
                reasons = DidNotFinishReasons(
                    bookId = 1,
                    reasons = setOf(DidNotFinishReason.TooSlow),
                ),
            )

            repository.save(
                reasons = DidNotFinishReasons(
                    bookId = 2,
                    ownWords = "Dull",
                ),
            )

            // ----- Act & Assert -----
            repository.observeAll().test {
                awaitItem() shouldBe mapOf(
                    1 to DidNotFinishReasons(
                        bookId = 1,
                        reasons = setOf(DidNotFinishReason.TooSlow),
                    ),
                    2 to DidNotFinishReasons(
                        bookId = 2,
                        ownWords = "Dull",
                    ),
                )

                activeUserId.value = null
                awaitItem() shouldBe emptyMap()
            }
        }
    }

    @Nested
    inner class Observe {
        @Test
        fun `emits empty reasons for the book while nothing is stored`() = runTest {
            // ----- Arrange -----
            // ----- Act & Assert -----
            repository.observe(bookId = 9).test {
                awaitItem() shouldBe DidNotFinishReasons(bookId = 9)
            }
        }
    }

    @Nested
    inner class Save {
        @Test
        fun `own words are trimmed before they are stored`() = runTest {
            // ----- Arrange -----
            val reasons = DidNotFinishReasons(
                bookId = 9,
                reasons = setOf(DidNotFinishReason.LostInterest),
                ownWords = "  Lost the plot \n",
            )

            // ----- Act -----
            repository.save(reasons = reasons)

            // ----- Assert -----
            dataSource.get(
                userId = 1,
                bookId = 9,
            ) shouldBe PrivateDidNotFinishReasonsEntity(
                userId = 1,
                bookId = 9,
                notTheRightTime = false,
                notMyKindOfWriting = false,
                tooSlow = false,
                lostInterest = true,
                unwantedContent = false,
                ownWords = "Lost the plot",
                updatedAt = 123_456L,
            )
        }

        @Test
        fun `blank own words with reasons store no own words`() = runTest {
            // ----- Arrange -----
            val reasons = DidNotFinishReasons(
                bookId = 9,
                reasons = setOf(DidNotFinishReason.TooSlow),
                ownWords = "   ",
            )

            // ----- Act -----
            repository.save(reasons = reasons)

            // ----- Assert -----
            dataSource.get(
                userId = 1,
                bookId = 9,
            )?.ownWords.shouldBeNull()

            repository.get(bookId = 9) shouldBe DidNotFinishReasons(
                bookId = 9,
                reasons = setOf(DidNotFinishReason.TooSlow),
            )
        }

        @Test
        fun `own words alone are stored`() = runTest {
            // ----- Arrange -----
            val reasons = DidNotFinishReasons(
                bookId = 9,
                ownWords = "Not for me",
            )

            // ----- Act -----
            repository.save(reasons = reasons)

            // ----- Assert -----
            repository.get(bookId = 9) shouldBe reasons
        }

        @Test
        fun `no reasons and no own words stores nothing`() = runTest {
            // ----- Arrange -----
            val reasons = DidNotFinishReasons(bookId = 9)

            // ----- Act -----
            repository.save(reasons = reasons)

            // ----- Assert -----
            dataSource.get(
                userId = 1,
                bookId = 9,
            ).shouldBeNull()
        }

        @Test
        fun `no reasons and blank own words deletes the stored row`() = runTest {
            // ----- Arrange -----
            repository.save(
                reasons = DidNotFinishReasons(
                    bookId = 9,
                    reasons = setOf(DidNotFinishReason.TooSlow),
                ),
            )

            // ----- Act -----
            repository.save(
                reasons = DidNotFinishReasons(
                    bookId = 9,
                    ownWords = " \t ",
                ),
            )

            // ----- Assert -----
            dataSource.get(
                userId = 1,
                bookId = 9,
            ).shouldBeNull()
        }

        @Test
        fun `throws NoUserIdFoundException when signed out`() = runTest {
            // ----- Arrange -----
            activeUserId.value = null

            // ----- Act & Assert -----
            shouldThrow<NoUserIdFoundException> {
                repository.save(
                    reasons = DidNotFinishReasons(
                        bookId = 9,
                        reasons = setOf(DidNotFinishReason.TooSlow),
                    ),
                )
            }
        }
    }
}
