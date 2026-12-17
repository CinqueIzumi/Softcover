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
import nl.rhaydus.softcover.core.corpus.data.datasource.BookCopyLocalDataSource
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookCopyEntity
import nl.rhaydus.softcover.core.domain.exception.NoUserIdFoundException
import nl.rhaydus.softcover.core.domain.model.AcquisitionKind
import nl.rhaydus.softcover.core.domain.model.AcquisitionSource
import nl.rhaydus.softcover.core.domain.model.BookCopy
import nl.rhaydus.softcover.core.domain.model.PricePaid
import nl.rhaydus.softcover.core.identity.domain.repository.UserIdentityRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.time.Clock
import kotlin.time.Instant

class BookCopyRepositoryImplTest {
    private class FakeDataSource : BookCopyLocalDataSource {
        val rows = MutableStateFlow<Map<Pair<Int, Int>, PrivateBookCopyEntity>>(emptyMap())

        override fun observeAll(userId: Int): Flow<List<PrivateBookCopyEntity>> =
            rows.map { all -> all.values.filter { it.userId == userId } }

        override fun observe(
            userId: Int,
            bookId: Int,
        ): Flow<PrivateBookCopyEntity?> = rows.map { it[userId to bookId] }

        override suspend fun get(
            userId: Int,
            bookId: Int,
        ): PrivateBookCopyEntity? = rows.value[userId to bookId]

        override suspend fun upsert(entity: PrivateBookCopyEntity) {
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
    private lateinit var repository: BookCopyRepositoryImpl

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

        repository = BookCopyRepositoryImpl(
            localDataSource = dataSource,
            userIdentityRepository = userIdentityRepository,
            clock = FixedClock(millis = 123_456L),
        )
    }

    @Nested
    inner class ObserveAll {
        @Test
        fun `keys the stored copies by book id for the active user only`() = runTest {
            // ----- Arrange -----
            dataSource.upsert(
                entity = PrivateBookCopyEntity(
                    userId = 2,
                    bookId = 99,
                    source = "gift",
                    updatedAt = 1L,
                ),
            )

            repository.save(
                copy = BookCopy(
                    bookId = 1,
                    source = AcquisitionSource.Preset(kind = AcquisitionKind.GIFT),
                ),
            )

            repository.save(
                copy = BookCopy(
                    bookId = 2,
                    source = AcquisitionSource.Other(text = "Friend"),
                ),
            )

            // ----- Act & Assert -----
            repository.observeAll().test {
                awaitItem() shouldBe mapOf(
                    1 to BookCopy(
                        bookId = 1,
                        source = AcquisitionSource.Preset(kind = AcquisitionKind.GIFT),
                    ),
                    2 to BookCopy(
                        bookId = 2,
                        source = AcquisitionSource.Other(text = "Friend"),
                    ),
                )

                activeUserId.value = null
                awaitItem() shouldBe emptyMap()
            }
        }

        @Test
        fun `a stored source name nothing maps to reads as no source`() = runTest {
            // ----- Arrange -----
            dataSource.upsert(
                entity = PrivateBookCopyEntity(
                    userId = 1,
                    bookId = 3,
                    source = "retired_source",
                    customSource = null,
                    updatedAt = 1L,
                ),
            )

            // ----- Act & Assert -----
            repository.observeAll().test {
                awaitItem() shouldBe mapOf(
                    3 to BookCopy(
                        bookId = 3,
                        source = null,
                    ),
                )
            }
        }
    }

    @Nested
    inner class Observe {
        @Test
        fun `emits an empty copy for the book while nothing is stored`() = runTest {
            // ----- Arrange -----
            // ----- Act & Assert -----
            repository.observe(bookId = 9).test {
                awaitItem() shouldBe BookCopy(bookId = 9)
            }
        }
    }

    @Nested
    inner class Save {
        @Test
        fun `an empty copy deletes the stored row`() = runTest {
            // ----- Arrange -----
            repository.save(
                copy = BookCopy(
                    bookId = 9,
                    source = AcquisitionSource.Preset(kind = AcquisitionKind.GIFT),
                ),
            )

            // ----- Act -----
            repository.save(copy = BookCopy(bookId = 9))

            // ----- Assert -----
            dataSource.get(
                userId = 1,
                bookId = 9,
            ).shouldBeNull()
        }

        @Test
        fun `other with whitespace-only text deletes the stored row`() = runTest {
            // ----- Arrange -----
            repository.save(
                copy = BookCopy(
                    bookId = 9,
                    source = AcquisitionSource.Preset(kind = AcquisitionKind.GIFT),
                ),
            )

            // ----- Act -----
            repository.save(
                copy = BookCopy(
                    bookId = 9,
                    source = AcquisitionSource.Other(text = "  \t"),
                ),
            )

            // ----- Assert -----
            dataSource.get(
                userId = 1,
                bookId = 9,
            ).shouldBeNull()
        }

        @Test
        fun `a preset is stored with the clock time and read back`() = runTest {
            // ----- Arrange -----
            val copy = BookCopy(
                bookId = 9,
                source = AcquisitionSource.Preset(kind = AcquisitionKind.LIBRARY),
            )

            // ----- Act -----
            repository.save(copy = copy)

            // ----- Assert -----
            dataSource.get(
                userId = 1,
                bookId = 9,
            ) shouldBe PrivateBookCopyEntity(
                userId = 1,
                bookId = 9,
                source = "library",
                customSource = null,
                updatedAt = 123_456L,
            )

            repository.get(bookId = 9) shouldBe copy
        }

        @Test
        fun `a copy with only a price is stored`() = runTest {
            // ----- Arrange -----
            val copy = BookCopy(
                bookId = 9,
                price = PricePaid(
                    amountThousandths = 8_500L,
                    currencyCode = "GBP",
                ),
            )

            // ----- Act -----
            repository.save(copy = copy)

            // ----- Assert -----
            dataSource.get(
                userId = 1,
                bookId = 9,
            ) shouldBe PrivateBookCopyEntity(
                userId = 1,
                bookId = 9,
                source = null,
                customSource = null,
                updatedAt = 123_456L,
                priceThousandths = 8_500L,
                priceCurrency = "GBP",
            )
        }

        @Test
        fun `a blank other source with a price is stored with no source`() = runTest {
            // ----- Arrange -----
            val price = PricePaid(
                amountThousandths = 8_500L,
                currencyCode = "GBP",
            )

            // ----- Act -----
            repository.save(
                copy = BookCopy(
                    bookId = 9,
                    source = AcquisitionSource.Other(text = "   "),
                    price = price,
                ),
            )

            // ----- Assert -----
            repository.get(bookId = 9) shouldBe BookCopy(
                bookId = 9,
                source = null,
                price = price,
            )
        }

        @Test
        fun `clearing both the source and the price deletes the stored row`() = runTest {
            // ----- Arrange -----
            repository.save(
                copy = BookCopy(
                    bookId = 9,
                    source = AcquisitionSource.Preset(kind = AcquisitionKind.BOUGHT_ONLINE),
                    price = PricePaid(
                        amountThousandths = 1_000L,
                        currencyCode = "EUR",
                    ),
                ),
            )

            // ----- Act -----
            repository.save(copy = BookCopy(bookId = 9))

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
                    copy = BookCopy(
                        bookId = 9,
                        source = AcquisitionSource.Preset(kind = AcquisitionKind.GIFT),
                    ),
                )
            }
        }
    }
}
