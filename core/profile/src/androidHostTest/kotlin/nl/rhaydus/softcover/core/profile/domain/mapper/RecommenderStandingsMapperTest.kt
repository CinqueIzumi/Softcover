package nl.rhaydus.softcover.core.profile.domain.mapper

import io.kotest.matchers.shouldBe
import nl.rhaydus.softcover.core.domain.model.BookRecommendation
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderRecord
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class RecommenderStandingsMapperTest {
    private fun person(
        id: Long,
        name: String,
    ) = Recommender(
        id = id,
        name = name,
        note = null,
    )

    private fun pick(
        recommenderId: Long,
        bookId: Int,
    ) = BookRecommendation(
        bookId = bookId,
        recommenderId = recommenderId,
        note = null,
    )

    @Nested
    inner class ToRecommenderStandings {
        @Test
        fun `a person with no books is included with an empty record`() {
            // ----- Arrange -----
            val people = listOf(
                person(
                    id = 1L,
                    name = "Sam",
                ),
            )

            // ----- Act -----
            val result = toRecommenderStandings(
                recommenders = people,
                recommendations = emptyList(),
                histories = emptyList(),
            )

            // ----- Assert -----
            result.single().record.recommended shouldBe 0
            result.single().record.read shouldBe 0
            result.single().record.averageRating shouldBe null
        }

        @Test
        fun `each person is credited only with their own picks`() {
            // ----- Arrange -----
            val people = listOf(
                person(
                    id = 1L,
                    name = "Sam",
                ),
                person(
                    id = 2L,
                    name = "Bea",
                ),
            )

            val picks = listOf(
                pick(
                    recommenderId = 1L,
                    bookId = 1,
                ),
                pick(
                    recommenderId = 1L,
                    bookId = 2,
                ),
                pick(
                    recommenderId = 2L,
                    bookId = 3,
                ),
            )

            // ----- Act -----
            val result = toRecommenderStandings(
                recommenders = people,
                recommendations = picks,
                histories = (1..3).map { readHistory(bookId = it) },
            )

            // ----- Assert -----
            result.associate { it.recommender.id to it.record.recommended } shouldBe mapOf(1L to 2, 2L to 1)
        }

        @Test
        fun `the record counts only picks on the shelf, by their status and rating`() {
            // ----- Arrange -----
            val people = listOf(
                person(
                    id = 1L,
                    name = "Sam",
                ),
            )

            val picks = (1..6).map {
                pick(
                    recommenderId = 1L,
                    bookId = it,
                )
            }

            val histories = listOf(
                readHistory(
                    bookId = 1,
                    rating = 4.0,
                ),
                readHistory(
                    bookId = 2,
                    rating = 3.0,
                ),
                readHistory(
                    bookId = 3,
                    rating = 5.0,
                ),
                readHistory(
                    bookId = 4,
                    status = BookStatus.WantToRead,
                ),
                readHistory(
                    bookId = 5,
                    status = BookStatus.None,
                ),
            )

            // ----- Act -----
            val result = toRecommenderStandings(
                recommenders = people,
                recommendations = picks,
                histories = histories,
            )

            // ----- Assert -----
            result.single().record shouldBe RecommenderRecord(
                recommended = 4,
                read = 3,
                averageRating = 4.0,
                stillOnYourList = 1,
            )
        }
    }
}
