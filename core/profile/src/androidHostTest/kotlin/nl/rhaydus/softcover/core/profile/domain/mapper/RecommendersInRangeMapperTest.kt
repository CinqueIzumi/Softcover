package nl.rhaydus.softcover.core.profile.domain.mapper

import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import nl.rhaydus.softcover.core.domain.model.BookRecommendation
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.core.domain.model.ReadHistory
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.domain.model.StatsRange
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class RecommendersInRangeMapperTest {
    private val june = StatsRange.Bounded(
        start = LocalDate(
            year = 2026,
            month = 6,
            day = 1,
        ),
        endInclusive = LocalDate(
            year = 2026,
            month = 6,
            day = 30,
        ),
    )

    private fun book(
        id: Int,
        status: BookStatus,
        finishedAt: String? = null,
        dateAdded: String = "2020-01-01",
    ): ReadHistory = readHistory(
        bookId = id,
        status = status,
        dateAdded = dateAdded,
        reads = listOfNotNull(
            finishedAt?.let {
                finishedRead(
                    id = id,
                    finishedAt = it,
                )
            },
        ),
    )

    private fun person(
        id: Long,
        name: String,
    ) = Recommender(
        id = id,
        name = name,
        note = null,
    )

    private fun recommendation(
        bookId: Int,
        recommenderId: Long,
    ) = BookRecommendation(
        bookId = bookId,
        recommenderId = recommenderId,
        note = null,
    )

    private fun map(
        books: List<ReadHistory>,
        recommendations: List<BookRecommendation>,
        recommenders: List<Recommender>,
    ) = toRecommendersInRange(
        histories = books,
        updates = emptyList(),
        recommendations = recommendations,
        recommenders = recommenders,
        range = june,
        timeZone = TimeZone.UTC,
    )

    @Nested
    inner class Scope {
        @Test
        fun `a book read in the range counts`() {
            // ----- Arrange -----
            val books = listOf(
                book(
                    id = 1,
                    status = BookStatus.Read,
                    finishedAt = "2026-06-10",
                ),
            )

            // ----- Act -----
            val result = map(
                books = books,
                recommendations = emptyList(),
                recommenders = emptyList(),
            )

            // ----- Assert -----
            result.baseCount shouldBe 1
        }

        @Test
        fun `a want to read book added in the range counts`() {
            // ----- Arrange -----
            val books = listOf(
                book(
                    id = 1,
                    status = BookStatus.WantToRead,
                    dateAdded = "2026-06-15",
                ),
            )

            // ----- Act -----
            val result = map(
                books = books,
                recommendations = emptyList(),
                recommenders = emptyList(),
            )

            // ----- Assert -----
            result.baseCount shouldBe 1
        }

        @Test
        fun `a book neither read nor added in the range counts nowhere`() {
            // ----- Arrange -----
            val sam = person(
                id = 1L,
                name = "Sam",
            )

            val books = listOf(
                book(
                    id = 1,
                    status = BookStatus.Read,
                    finishedAt = "2025-01-10",
                    dateAdded = "2025-01-01",
                ),
            )

            // ----- Act -----
            val result = map(
                books = books,
                recommendations = listOf(
                    recommendation(
                        bookId = 1,
                        recommenderId = 1L,
                    ),
                ),
                recommenders = listOf(sam),
            )

            // ----- Assert -----
            listOf(result.baseCount, result.recommendedBookCount, result.people.size) shouldBe listOf(0, 0, 0)
        }

        @Test
        fun `an unparseable date added does not put an unread book in scope`() {
            // ----- Arrange -----
            val books = listOf(
                book(
                    id = 1,
                    status = BookStatus.WantToRead,
                    dateAdded = "garbage",
                ),
            )

            // ----- Act -----
            val result = map(
                books = books,
                recommendations = emptyList(),
                recommenders = emptyList(),
            )

            // ----- Assert -----
            result.baseCount shouldBe 0
        }

        @Test
        fun `a book with no status counts nowhere`() {
            // ----- Arrange -----
            val sam = person(
                id = 1L,
                name = "Sam",
            )

            val books = listOf(
                book(
                    id = 1,
                    status = BookStatus.None,
                    dateAdded = "2026-06-15",
                ),
            )

            // ----- Act -----
            val result = map(
                books = books,
                recommendations = listOf(
                    recommendation(
                        bookId = 1,
                        recommenderId = 1L,
                    ),
                ),
                recommenders = listOf(sam),
            )

            // ----- Assert -----
            listOf(
                result.baseCount,
                result.recommendedBookCount,
                result.people.size,
            ) shouldBe listOf(0, 0, 0)

            result.hasAnyRecommendation shouldBe false
        }
    }

    @Nested
    inner class Counts {
        @Test
        fun `the base covers recommended and unrecommended books in scope`() {
            // ----- Arrange -----
            val sam = person(
                id = 1L,
                name = "Sam",
            )

            val books = listOf(
                book(
                    id = 1,
                    status = BookStatus.WantToRead,
                    dateAdded = "2026-06-02",
                ),
                book(
                    id = 2,
                    status = BookStatus.WantToRead,
                    dateAdded = "2026-06-03",
                ),
                book(
                    id = 3,
                    status = BookStatus.WantToRead,
                    dateAdded = "2026-06-04",
                ),
            )

            // ----- Act -----
            val result = map(
                books = books,
                recommendations = listOf(
                    recommendation(
                        bookId = 1,
                        recommenderId = 1L,
                    ),
                ),
                recommenders = listOf(sam),
            )

            // ----- Assert -----
            result.baseCount shouldBe 3
            result.recommendedBookCount shouldBe 1
        }

        @Test
        fun `a book recommended by two people is counted once`() {
            // ----- Arrange -----
            val books = listOf(
                book(
                    id = 1,
                    status = BookStatus.WantToRead,
                    dateAdded = "2026-06-02",
                ),
            )

            // ----- Act -----
            val result = map(
                books = books,
                recommendations = listOf(
                    recommendation(
                        bookId = 1,
                        recommenderId = 1L,
                    ),
                    recommendation(
                        bookId = 1,
                        recommenderId = 2L,
                    ),
                ),
                recommenders = listOf(
                    person(
                        id = 1L,
                        name = "Sam",
                    ),
                    person(
                        id = 2L,
                        name = "Ana",
                    ),
                ),
            )

            // ----- Assert -----
            result.recommendedBookCount shouldBe 1
            result.people.size shouldBe 2
        }

        @Test
        fun `a recommendation from a missing recommender is ignored`() {
            // ----- Arrange -----
            val books = listOf(
                book(
                    id = 1,
                    status = BookStatus.WantToRead,
                    dateAdded = "2026-06-02",
                ),
            )

            // ----- Act -----
            val result = map(
                books = books,
                recommendations = listOf(
                    recommendation(
                        bookId = 1,
                        recommenderId = 99L,
                    ),
                ),
                recommenders = listOf(
                    person(
                        id = 1L,
                        name = "Sam",
                    ),
                ),
            )

            // ----- Assert -----
            result.recommendedBookCount shouldBe 0
            result.hasAnyRecommendation shouldBe false
        }
    }

    @Nested
    inner class HasAnyRecommendation {
        @Test
        fun `is true when the only recommendations are outside the range`() {
            // ----- Arrange -----
            val books = listOf(
                book(
                    id = 1,
                    status = BookStatus.WantToRead,
                    dateAdded = "2025-02-02",
                ),
            )

            // ----- Act -----
            val result = map(
                books = books,
                recommendations = listOf(
                    recommendation(
                        bookId = 1,
                        recommenderId = 1L,
                    ),
                ),
                recommenders = listOf(
                    person(
                        id = 1L,
                        name = "Sam",
                    ),
                ),
            )

            // ----- Assert -----
            result.hasAnyRecommendation shouldBe true
            result.people shouldBe emptyList()
        }

        @Test
        fun `is false when the only recommendations are on books with no status`() {
            // ----- Arrange -----
            val books = listOf(
                book(
                    id = 1,
                    status = BookStatus.None,
                    dateAdded = "2026-06-02",
                ),
            )

            // ----- Act -----
            val result = map(
                books = books,
                recommendations = listOf(
                    recommendation(
                        bookId = 1,
                        recommenderId = 1L,
                    ),
                ),
                recommenders = listOf(
                    person(
                        id = 1L,
                        name = "Sam",
                    ),
                ),
            )

            // ----- Assert -----
            result.hasAnyRecommendation shouldBe false
        }
    }

    @Nested
    inner class People {
        @Test
        fun `are ordered by recommended count then name ignoring case`() {
            // ----- Arrange -----
            val books = (1..4).map {
                book(
                    id = it,
                    status = BookStatus.WantToRead,
                    dateAdded = "2026-06-02",
                )
            }

            val recommendations = listOf(
                recommendation(
                    bookId = 1,
                    recommenderId = 1L,
                ),
                recommendation(
                    bookId = 1,
                    recommenderId = 2L,
                ),
                recommendation(
                    bookId = 2,
                    recommenderId = 3L,
                ),
                recommendation(
                    bookId = 3,
                    recommenderId = 3L,
                ),
                recommendation(
                    bookId = 4,
                    recommenderId = 3L,
                ),
            )

            // ----- Act -----
            val result = map(
                books = books,
                recommendations = recommendations,
                recommenders = listOf(
                    person(
                        id = 1L,
                        name = "zed",
                    ),
                    person(
                        id = 2L,
                        name = "Ana",
                    ),
                    person(
                        id = 3L,
                        name = "Mo",
                    ),
                ),
            )

            // ----- Assert -----
            result.people.map { it.recommender.name } shouldBe listOf("Mo", "Ana", "zed")
        }

        @Test
        fun `a recommender with no pick in scope is absent`() {
            // ----- Arrange -----
            val books = listOf(
                book(
                    id = 1,
                    status = BookStatus.WantToRead,
                    dateAdded = "2026-06-02",
                ),
            )

            // ----- Act -----
            val result = map(
                books = books,
                recommendations = listOf(
                    recommendation(
                        bookId = 1,
                        recommenderId = 1L,
                    ),
                ),
                recommenders = listOf(
                    person(
                        id = 1L,
                        name = "Sam",
                    ),
                    person(
                        id = 2L,
                        name = "Idle",
                    ),
                ),
            )

            // ----- Assert -----
            result.people.map { it.recommender.name } shouldBe listOf("Sam")
        }
    }
}
