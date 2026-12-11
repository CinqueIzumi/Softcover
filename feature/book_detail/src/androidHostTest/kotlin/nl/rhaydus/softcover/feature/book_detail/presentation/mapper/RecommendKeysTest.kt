package nl.rhaydus.softcover.feature.book_detail.presentation.mapper

import io.kotest.matchers.shouldBe
import nl.rhaydus.softcover.core.domain.model.Recommender
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class RecommendKeysTest {
    @Nested
    inner class OrderedByCount {
        @Test
        fun `puts the most recommending person first`() {
            // ----- Arrange -----
            val recommenders = listOf(
                Recommender(
                    id = 1,
                    name = "Ann",
                    note = null,
                ),
                Recommender(
                    id = 2,
                    name = "Bob",
                    note = null,
                ),
                Recommender(
                    id = 3,
                    name = "Cy",
                    note = null,
                ),
            )

            // ----- Act -----
            val result = recommenders.orderedByCount(counts = mapOf(1L to 1, 2L to 5, 3L to 3))

            // ----- Assert -----
            result.map { it.name } shouldBe listOf("Bob", "Cy", "Ann")
        }

        @Test
        fun `orders ties by name ignoring case and puts uncounted people last`() {
            // ----- Arrange -----
            val recommenders = listOf(
                Recommender(
                    id = 1,
                    name = "zed",
                    note = null,
                ),
                Recommender(
                    id = 2,
                    name = "Amy",
                    note = null,
                ),
                Recommender(
                    id = 3,
                    name = "bea",
                    note = null,
                ),
                Recommender(
                    id = 4,
                    name = "Quin",
                    note = null,
                ),
            )

            // ----- Act -----
            val result = recommenders.orderedByCount(counts = mapOf(1L to 2, 2L to 2, 3L to 2))

            // ----- Assert -----
            result.map { it.name } shouldBe listOf("Amy", "bea", "zed", "Quin")
        }
    }
}
