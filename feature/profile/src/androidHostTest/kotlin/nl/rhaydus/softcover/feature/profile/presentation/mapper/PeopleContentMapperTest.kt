package nl.rhaydus.softcover.feature.profile.presentation.mapper

import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import nl.rhaydus.softcover.core.component.header.PageMastheadSubtitle
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderRecord
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderStanding
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class PeopleContentMapperTest {
    private fun standing(
        id: Long,
        name: String,
        recommended: Int,
    ) = RecommenderStanding(
        recommender = Recommender(
            id = id,
            name = name,
            note = null,
        ),
        record = RecommenderRecord(
            recommended = recommended,
            read = 0,
            averageRating = null,
            stillOnYourList = 0,
        ),
    )

    @Nested
    inner class Loading {
        @Test
        fun `no standings yet gives masked rows and no footnote`() {
            // ----- Arrange -----
            val standings = null

            // ----- Act -----
            val result = peopleContentUiModel(standings = standings)

            // ----- Assert -----
            listOf(
                result.masthead.isLoading,
                result.rows.isNotEmpty(),
                result.rows.all { it.isLoading },
                result.footnote,
            ) shouldBe listOf(true, true, true, null)
        }
    }

    @Nested
    inner class Empty {
        @Test
        fun `nobody yet gives no rows, no footnote and the add-someone prompt`() {
            // ----- Arrange -----
            val standings = emptyList<RecommenderStanding>()

            // ----- Act -----
            val result = peopleContentUiModel(standings = standings)

            // ----- Assert -----
            listOf(
                result.rows.size,
                result.footnote,
                result.masthead.isLoading,
                result.masthead.subtitle.shouldBeInstanceOf<PageMastheadSubtitle.Text>().text.startsWith("No one yet"),
            ) shouldBe listOf(0, null, false, true)
        }
    }

    @Nested
    inner class Filled {
        @Test
        fun `rows follow the standings order with a footnote and the everyone subtitle`() {
            // ----- Arrange -----
            val standings = listOf(
                standing(
                    id = 2L,
                    name = "Bea",
                    recommended = 3,
                ),
                standing(
                    id = 1L,
                    name = "Sam",
                    recommended = 0,
                ),
            )

            // ----- Act -----
            val result = peopleContentUiModel(standings = standings)

            // ----- Assert -----
            listOf(
                result.rows.map { it.key },
                result.footnote == null,
                result.masthead.isLoading,
                result.masthead.subtitle.shouldBeInstanceOf<PageMastheadSubtitle.Text>().text.startsWith("Everyone"),
            ) shouldBe listOf(listOf(2L, 1L), false, false, true)
        }
    }
}
