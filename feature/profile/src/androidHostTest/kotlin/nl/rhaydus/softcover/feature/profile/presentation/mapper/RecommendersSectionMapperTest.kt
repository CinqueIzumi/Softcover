package nl.rhaydus.softcover.feature.profile.presentation.mapper

import io.kotest.matchers.shouldBe
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.domain.model.StatsScope
import nl.rhaydus.softcover.core.domain.model.StatsWindow
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderRecord
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderStanding
import nl.rhaydus.softcover.core.profile.domain.model.RecommendersInRange
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class RecommendersSectionMapperTest {
    private fun standing(
        id: Long,
        name: String,
        recommended: Int,
        read: Int,
        averageRating: Double?,
    ) = RecommenderStanding(
        recommender = Recommender(
            id = id,
            name = name,
            note = null,
        ),
        record = RecommenderRecord(
            recommended = recommended,
            read = read,
            averageRating = averageRating,
            stillOnYourList = 0,
        ),
    )

    private fun inRange(
        baseCount: Int = 10,
        recommendedBookCount: Int = 3,
        hasAnyRecommendation: Boolean = true,
        vararg people: RecommenderStanding,
    ) = RecommendersInRange(
        baseCount = baseCount,
        recommendedBookCount = recommendedBookCount,
        hasAnyRecommendation = hasAnyRecommendation,
        people = people.toList(),
    )

    private fun descriptionOf(
        recommenders: RecommendersInRange,
        scope: StatsScope = StatsScope.AllTime,
    ) = recommendersSectionUiModel(
        recommenders = recommenders,
        scope = scope,
    ).header.description?.joinToString("") { it.text }

    @Nested
    inner class Loading {
        @Test
        fun `no recommenders yet gives masked rows and no footnote`() {
            // ----- Arrange -----
            val recommenders: RecommendersInRange? = null

            // ----- Act -----
            val result = recommendersSectionUiModel(
                recommenders = recommenders,
                scope = StatsScope.AllTime,
            )

            // ----- Assert -----
            listOf(
                result.header.isLoading,
                result.rows.isNotEmpty(),
                result.rows.all { it.isLoading },
                result.footnote,
            ) shouldBe listOf(true, true, true, null)
        }
    }

    @Nested
    inner class Description {
        @Test
        fun `counts books and people in the plural with the scope phrase`() {
            // ----- Arrange -----
            val recommenders = inRange(
                7,
                3,
                true,
                standing(
                    1,
                    "Sam",
                    2,
                    2,
                    null,
                ),
                standing(
                    2,
                    "Jun",
                    1,
                    1,
                    null,
                ),
            )

            // ----- Act -----
            val result = descriptionOf(
                recommenders,
                StatsScope.CalendarYear(2026),
            )

            // ----- Assert -----
            result shouldBe "3 of your 7 books in 2026 came recommended, from 2 people. " +
                "Ordered by how many they suggested."
        }

        @Test
        fun `uses the singular for one book and one person`() {
            // ----- Arrange -----
            val recommenders = inRange(
                1,
                1,
                true,
                standing(
                    1,
                    "Sam",
                    1,
                    1,
                    null,
                ),
            )

            // ----- Act -----
            val result = descriptionOf(
                recommenders,
                StatsScope.Rolling(StatsWindow.LAST_30_DAYS),
            )

            // ----- Assert -----
            result shouldBe "1 of your 1 book in the last 30 days came recommended, from 1 person. " +
                "Ordered by how many they suggested."
        }

        @Test
        fun `all time has no scope phrase`() {
            // ----- Arrange -----
            val recommenders = inRange(
                12,
                4,
                true,
                standing(
                    1,
                    "Sam",
                    4,
                    4,
                    null,
                ),
            )

            // ----- Act -----
            val result = descriptionOf(recommenders)

            // ----- Assert -----
            result shouldBe "4 of your 12 books came recommended, from 1 person. " +
                "Ordered by how many they suggested."
        }
    }

    @Nested
    inner class Rows {
        @Test
        fun `an average shows with one decimal`() {
            // ----- Arrange -----
            val recommenders = inRange(
                10,
                5,
                true,
                standing(
                    1,
                    "Sam",
                    5,
                    4,
                    4.2,
                ),
            )

            // ----- Act -----
            val result = recommendersSectionUiModel(
                recommenders = recommenders,
                scope = StatsScope.AllTime,
            )

            // ----- Assert -----
            result.rows.single().caption shouldBe "Recommended 5 · Read 4, average 4.2"
        }

        @Test
        fun `no average leaves the caption without one`() {
            // ----- Arrange -----
            val recommenders = inRange(
                10,
                2,
                true,
                standing(
                    1,
                    "Sam",
                    2,
                    2,
                    null,
                ),
            )

            // ----- Act -----
            val result = recommendersSectionUiModel(
                recommenders = recommenders,
                scope = StatsScope.AllTime,
            )

            // ----- Assert -----
            result.rows.single().caption shouldBe "Recommended 2 · Read 2"
        }

        @Test
        fun `a recommender with nothing read shows none read yet`() {
            // ----- Arrange -----
            val recommenders = inRange(
                10,
                1,
                true,
                standing(
                    1,
                    "Sam",
                    1,
                    0,
                    null,
                ),
            )

            // ----- Act -----
            val result = recommendersSectionUiModel(
                recommenders = recommenders,
                scope = StatsScope.AllTime,
            )

            // ----- Assert -----
            result.rows.single().caption shouldBe "Recommended 1 · None read yet"
        }

        @Test
        fun `a person with no books yet shows no books yet`() {
            // ----- Arrange -----
            val standing = standing(
                1,
                "Sam",
                0,
                0,
                null,
            )

            // ----- Act -----
            val result = standing.toRow()

            // ----- Assert -----
            result.caption shouldBe "No books yet"
        }

        @Test
        fun `rows come with a footnote and are not loading`() {
            // ----- Arrange -----
            val recommenders = inRange(
                10,
                1,
                true,
                standing(
                    1,
                    "Sam",
                    1,
                    1,
                    null,
                ),
            )

            // ----- Act -----
            val result = recommendersSectionUiModel(
                recommenders = recommenders,
                scope = StatsScope.AllTime,
            )

            // ----- Assert -----
            listOf(
                result.footnote != null,
                result.header.isLoading,
                result.rows.single().isLoading,
            ) shouldBe listOf(true, false, false)
        }
    }

    @Nested
    inner class Empty {
        @Test
        fun `nobody in a narrower scope names the scope`() {
            // ----- Arrange -----
            val recommenders = inRange(
                5,
                0,
                true,
            )

            // ----- Act -----
            val result = recommendersSectionUiModel(
                recommenders = recommenders,
                scope = StatsScope.CalendarYear(2025),
            )

            // ----- Assert -----
            listOf(
                result.header.description?.joinToString("") { it.text },
                result.rows.size,
                result.footnote,
            ) shouldBe listOf("No recommended books in 2025.", 0, null)
        }

        @Test
        fun `no recommendation at all points to the Your copy panel`() {
            // ----- Arrange -----
            val recommenders = inRange(
                5,
                0,
                false,
            )

            // ----- Act -----
            val result = recommendersSectionUiModel(
                recommenders = recommenders,
                scope = StatsScope.CalendarYear(2025),
            )

            // ----- Assert -----
            listOf(
                result.header.description?.joinToString("") { it.text },
                result.rows.size,
                result.footnote,
            ) shouldBe listOf(
                "Nobody has passed a book along yet. Note who did from a book's Your copy panel.",
                0,
                null,
            )
        }

        @Test
        fun `all time with recommendations elsewhere falls back to the none-yet line`() {
            // ----- Arrange -----
            val recommenders = inRange(
                5,
                0,
                true,
            )

            // ----- Act -----
            val result = descriptionOf(recommenders)

            // ----- Assert -----
            result shouldBe "Nobody has passed a book along yet. Note who did from a book's Your copy panel."
        }
    }
}
