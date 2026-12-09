package nl.rhaydus.softcover.feature.widget.domain.util

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.model.BookListSummary
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.core.domain.model.PoolSummary
import nl.rhaydus.softcover.core.lists.domain.repository.ListsRepository
import nl.rhaydus.softcover.feature.widget.domain.model.RandomPickCadence
import nl.rhaydus.softcover.feature.widget.domain.model.RandomPickCandidates
import nl.rhaydus.softcover.feature.widget.domain.model.RandomPickPool
import nl.rhaydus.softcover.feature.widget.domain.model.RandomPickSettings
import nl.rhaydus.softcover.feature.widget.domain.model.RandomPickSource
import nl.rhaydus.softcover.feature.widget.domain.model.RandomPickState
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.random.Random
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

class RandomPickSelectionTest {
    private val firstCandidate = object : Random() {
        override fun nextBits(bitCount: Int): Int = 0
    }
    private val amsterdam = TimeZone.of("Europe/Amsterdam")

    private fun list(
        id: Int,
        slug: String = "list-$id",
    ): BookListSummary = BookListSummary(
        id = id,
        name = "List $id",
        slug = slug,
        ranked = false,
        bookCount = 0,
    )

    private fun candidates(
        lists: List<BookListSummary> = emptyList(),
        wantToRead: PoolSummary = PoolSummary.Empty,
        unreadOnLists: Map<Int, PoolSummary> = emptyMap(),
    ): RandomPickCandidates = RandomPickCandidates(
        lists = lists,
        wantToRead = wantToRead,
        unreadOnLists = unreadOnLists,
    )

    private fun summary(size: Int): PoolSummary = PoolSummary(
        size = size,
        idSum = size.toLong(),
    )

    private class SetPool(ids: Set<Int>) : RandomPickPool {
        private val sorted = ids.sorted()

        override val size: Int = sorted.size

        override suspend fun contains(bookId: Int): Boolean = bookId in sorted

        override suspend fun bookIdAt(
            offset: Int,
            excludedBookId: Int?,
        ): Int? = sorted.filter { it != excludedBookId }.getOrNull(offset)
    }

    private fun at(
        day: Int,
        hour: Int,
        minute: Int = 0,
    ): Instant = LocalDateTime(
        year = 2024,
        month = 3,
        day = day,
        hour = hour,
        minute = minute,
    ).toInstant(amsterdam)

    @Nested
    inner class PoolFor {
        private val booksRepository: BooksRepository = mockk()
        private val listsRepository: ListsRepository = mockk()

        private fun RandomPickCandidates.pool(source: RandomPickSource): RandomPickPool? = poolFor(
            source = source,
            booksRepository = booksRepository,
            listsRepository = listsRepository,
        )

        @Test
        fun `want to read draws from the want to read shelf`() = runTest {
            // ----- Arrange -----
            val candidates = candidates(
                wantToRead = summary(size = 2),
                unreadOnLists = mapOf(1 to summary(size = 5)),
            )

            coEvery {
                booksRepository.getStatusPoolBookIdAt(
                    status = BookStatus.WantToRead,
                    offset = 1,
                    excludedBookId = null,
                )
            } returns 7

            // ----- Act -----
            val pool = candidates.pool(source = RandomPickSource.WantToRead).shouldNotBeNull()

            // ----- Assert -----
            pool.size shouldBe 2

            pool.bookIdAt(
                offset = 1,
                excludedBookId = null,
            ) shouldBe 7
        }

        @Test
        fun `owned draws from the owned list's unread books`() = runTest {
            // ----- Arrange -----
            val candidates = candidates(
                lists = listOf(
                    list(id = 1),
                    list(
                        id = 2,
                        slug = "owned",
                    ),
                ),
                wantToRead = summary(size = 9),
                unreadOnLists = mapOf(
                    1 to summary(size = 1),
                    2 to summary(size = 3),
                ),
            )

            coEvery {
                listsRepository.getListPoolBookIdAt(
                    listId = 2,
                    statuses = UNREAD_STATUSES,
                    offset = 0,
                    excludedBookId = 5,
                )
            } returns 20

            // ----- Act -----
            val pool = candidates.pool(source = RandomPickSource.Owned).shouldNotBeNull()

            // ----- Assert -----
            pool.size shouldBe 3

            pool.bookIdAt(
                offset = 0,
                excludedBookId = 5,
            ) shouldBe 20
        }

        @Test
        fun `a user list draws from that list's unread books`() = runTest {
            // ----- Arrange -----
            val candidates = candidates(
                lists = listOf(
                    list(id = 1),
                    list(id = 2),
                ),
                unreadOnLists = mapOf(2 to summary(size = 4)),
            )

            coEvery {
                listsRepository.isInListPool(
                    listId = 2,
                    bookId = 20,
                    statuses = UNREAD_STATUSES,
                )
            } returns true

            // ----- Act -----
            val pool = candidates.pool(source = RandomPickSource.UserList(listId = 2)).shouldNotBeNull()

            // ----- Assert -----
            pool.size shouldBe 4
            pool.contains(bookId = 20) shouldBe true
        }

        @Test
        fun `a list with no unread books gives an empty pool`() {
            // ----- Arrange -----
            val candidates = candidates(lists = listOf(list(id = 1)))

            // ----- Act -----
            val pool = candidates.pool(source = RandomPickSource.UserList(listId = 1))

            // ----- Assert -----
            pool.shouldNotBeNull().size shouldBe 0
        }

        @Test
        fun `a missing list gives no pool instead of the want to read shelf`() {
            // ----- Arrange -----
            val candidates = candidates(wantToRead = summary(size = 7))

            // ----- Act -----
            val pool = candidates.pool(source = RandomPickSource.UserList(listId = 99))

            // ----- Assert -----
            pool.shouldBeNull()
        }

        @Test
        fun `owned without an owned list gives no pool`() {
            // ----- Arrange -----
            val candidates = candidates(
                lists = listOf(list(id = 1)),
                unreadOnLists = mapOf(1 to summary(size = 1)),
            )

            // ----- Act -----
            val pool = candidates.pool(source = RandomPickSource.Owned)

            // ----- Assert -----
            pool.shouldBeNull()
        }
    }

    @Nested
    inner class ResolvePick {
        private val pool: RandomPickPool = SetPool(setOf(1, 2))

        private suspend fun resolve(
            state: RandomPickState,
            cadence: RandomPickCadence,
            now: Instant,
            pool: RandomPickPool = this.pool,
        ): RandomPickState = resolvePick(
            state = state,
            cadence = cadence,
            pool = pool,
            now = now,
            timeZone = amsterdam,
            random = firstCandidate,
        )

        @Test
        fun `daily keeps the pick until local midnight`() = runTest {
            // ----- Arrange -----
            val state = RandomPickState(
                pickedBookId = 2,
                pickedAtMillis = at(
                    day = 10,
                    hour = 0,
                ).toEpochMilliseconds(),
            )

            // ----- Act -----
            val result = resolve(
                state = state,
                cadence = RandomPickCadence.Daily,
                now = at(
                    day = 10,
                    hour = 23,
                    minute = 59,
                ),
            )

            // ----- Assert -----
            result shouldBe state
        }

        @Test
        fun `daily re-picks after local midnight`() = runTest {
            // ----- Arrange -----
            val state = RandomPickState(
                pickedBookId = 2,
                pickedAtMillis = at(
                    day = 10,
                    hour = 23,
                    minute = 59,
                ).toEpochMilliseconds(),
            )

            val now = at(
                day = 11,
                hour = 0,
            )

            // ----- Act -----
            val result = resolve(
                state = state,
                cadence = RandomPickCadence.Daily,
                now = now,
            )

            // ----- Assert -----
            result shouldBe RandomPickState(
                pickedBookId = 1,
                pickedAtMillis = now.toEpochMilliseconds(),
            )
        }

        @Test
        fun `weekly keeps the pick just before seven days`() = runTest {
            // ----- Arrange -----
            val pickedAt = at(
                day = 1,
                hour = 9,
            )

            val state = RandomPickState(
                pickedBookId = 2,
                pickedAtMillis = pickedAt.toEpochMilliseconds(),
            )

            // ----- Act -----
            val result = resolve(
                state = state,
                cadence = RandomPickCadence.Weekly,
                now = pickedAt + 7.days - 1.milliseconds,
            )

            // ----- Assert -----
            result shouldBe state
        }

        @Test
        fun `weekly re-picks at seven days`() = runTest {
            // ----- Arrange -----
            val pickedAt = at(
                day = 1,
                hour = 9,
            )

            val now = pickedAt + 7.days

            val state = RandomPickState(
                pickedBookId = 2,
                pickedAtMillis = pickedAt.toEpochMilliseconds(),
            )

            // ----- Act -----
            val result = resolve(
                state = state,
                cadence = RandomPickCadence.Weekly,
                now = now,
            )

            // ----- Assert -----
            result shouldBe RandomPickState(
                pickedBookId = 1,
                pickedAtMillis = now.toEpochMilliseconds(),
            )
        }

        @Test
        fun `on shuffle only never expires`() = runTest {
            // ----- Arrange -----
            val pickedAt = at(
                day = 1,
                hour = 9,
            )

            val state = RandomPickState(
                pickedBookId = 2,
                pickedAtMillis = pickedAt.toEpochMilliseconds(),
            )

            // ----- Act -----
            val result = resolve(
                state = state,
                cadence = RandomPickCadence.OnShuffleOnly,
                now = pickedAt + 3650.days,
            )

            // ----- Assert -----
            result shouldBe state
        }

        @Test
        fun `re-picks when the picked book left the pool`() = runTest {
            // ----- Arrange -----
            val now = at(
                day = 10,
                hour = 10,
            )

            val state = RandomPickState(
                pickedBookId = 99,
                pickedAtMillis = at(
                    day = 10,
                    hour = 8,
                ).toEpochMilliseconds(),
            )

            // ----- Act -----
            val result = resolve(
                state = state,
                cadence = RandomPickCadence.Daily,
                now = now,
            )

            // ----- Assert -----
            result shouldBe RandomPickState(
                pickedBookId = 1,
                pickedAtMillis = now.toEpochMilliseconds(),
            )
        }

        @Test
        fun `picks when nothing was picked yet`() = runTest {
            // ----- Arrange -----
            val now = at(
                day = 10,
                hour = 10,
            )

            // ----- Act -----
            val result = resolve(
                state = RandomPickState(),
                cadence = RandomPickCadence.OnShuffleOnly,
                now = now,
            )

            // ----- Assert -----
            result shouldBe RandomPickState(
                pickedBookId = 1,
                pickedAtMillis = now.toEpochMilliseconds(),
            )
        }

        @Test
        fun `a re-pick excludes the current book when the pool has more than one`() = runTest {
            // ----- Arrange -----
            val state = RandomPickState(
                pickedBookId = 1,
                pickedAtMillis = at(
                    day = 1,
                    hour = 8,
                ).toEpochMilliseconds(),
            )

            // ----- Act -----
            val result = resolve(
                state = state,
                cadence = RandomPickCadence.Daily,
                now = at(
                    day = 10,
                    hour = 10,
                ),
            )

            // ----- Assert -----
            result.pickedBookId shouldBe 2
        }

        @Test
        fun `an empty pool gives no pick`() = runTest {
            // ----- Arrange -----
            val state = RandomPickState(
                pickedBookId = 1,
                pickedAtMillis = at(
                    day = 10,
                    hour = 8,
                ).toEpochMilliseconds(),
            )

            // ----- Act -----
            val result = resolve(
                state = state,
                cadence = RandomPickCadence.Daily,
                now = at(
                    day = 10,
                    hour = 10,
                ),
                pool = SetPool(emptySet()),
            )

            // ----- Assert -----
            result shouldBe RandomPickState()
        }
    }

    @Nested
    inner class ShufflePick {
        @Test
        fun `always changes the pick when the pool has more than one book`() = runTest {
            // ----- Arrange -----
            val now = at(
                day = 10,
                hour = 10,
            )

            val state = RandomPickState(
                pickedBookId = 1,
                pickedAtMillis = 0L,
            )

            // ----- Act -----
            val result = shufflePick(
                state = state,
                pool = SetPool((1..3).toSet()),
                now = now,
                random = firstCandidate,
            )

            // ----- Assert -----
            result shouldBe RandomPickState(
                pickedBookId = 2,
                pickedAtMillis = now.toEpochMilliseconds(),
            )
        }

        @Test
        fun `a single book pool returns that book again`() = runTest {
            // ----- Arrange -----
            val now = at(
                day = 10,
                hour = 10,
            )

            val state = RandomPickState(
                pickedBookId = 1,
                pickedAtMillis = 0L,
            )

            // ----- Act -----
            val result = shufflePick(
                state = state,
                pool = SetPool(setOf(1)),
                now = now,
                random = firstCandidate,
            )

            // ----- Assert -----
            result shouldBe RandomPickState(
                pickedBookId = 1,
                pickedAtMillis = now.toEpochMilliseconds(),
            )
        }

        @Test
        fun `an empty pool gives no pick`() = runTest {
            // ----- Arrange -----
            val state = RandomPickState(
                pickedBookId = 1,
                pickedAtMillis = 0L,
            )

            // ----- Act -----
            val result = shufflePick(
                state = state,
                pool = SetPool(emptySet()),
                now = at(
                    day = 10,
                    hour = 10,
                ),
                random = firstCandidate,
            )

            // ----- Assert -----
            result.pickedBookId.shouldBeNull()
            result.pickedAtMillis.shouldBeNull()
        }
    }

    @Nested
    inner class WeeklyPickExpiry {
        @Test
        fun `weekly expires seven days after the pick`() {
            // ----- Arrange -----
            val pickedAt = at(
                day = 1,
                hour = 9,
            )

            // ----- Act -----
            val result = weeklyPickExpiry(
                settings = RandomPickSettings(cadence = RandomPickCadence.Weekly),
                state = RandomPickState(
                    pickedBookId = 1,
                    pickedAtMillis = pickedAt.toEpochMilliseconds(),
                ),
            )

            // ----- Assert -----
            result shouldBe pickedAt + 7.days
        }

        @Test
        fun `daily and on shuffle only never expire`() {
            // ----- Arrange -----
            val state = RandomPickState(
                pickedBookId = 1,
                pickedAtMillis = at(
                    day = 1,
                    hour = 9,
                ).toEpochMilliseconds(),
            )

            // ----- Act -----
            val daily = weeklyPickExpiry(
                settings = RandomPickSettings(cadence = RandomPickCadence.Daily),
                state = state,
            )

            val onShuffleOnly = weeklyPickExpiry(
                settings = RandomPickSettings(cadence = RandomPickCadence.OnShuffleOnly),
                state = state,
            )

            // ----- Assert -----
            daily.shouldBeNull()
            onShuffleOnly.shouldBeNull()
        }

        @Test
        fun `weekly without a pick has no expiry`() {
            // ----- Arrange -----
            val settings = RandomPickSettings(cadence = RandomPickCadence.Weekly)

            // ----- Act -----
            val result = weeklyPickExpiry(
                settings = settings,
                state = RandomPickState(),
            )

            // ----- Assert -----
            result.shouldBeNull()
        }
    }
}
