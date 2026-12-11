package nl.rhaydus.softcover.core.database.mapper

import io.kotest.matchers.shouldBe
import nl.rhaydus.softcover.core.database.model.BookUserTagEntity
import nl.rhaydus.softcover.core.domain.model.TagCategory
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class UserTagEntityMapperTest {
    private fun row(
        name: String,
        category: TagCategory,
    ) = BookUserTagEntity(
        bookId = 5,
        category = category.name,
        name = name,
        spoiler = false,
    )

    @Nested
    inner class ToModel {
        @Test
        fun `a row with an unknown category name falls back to other`() {
            // ----- Arrange -----
            val entity = BookUserTagEntity(
                bookId = 5,
                category = "REMOVED_CATEGORY",
                name = "Legacy",
                spoiler = false,
            )

            // ----- Act -----
            val result = entity.toModel()

            // ----- Assert -----
            result.category shouldBe TagCategory.OTHER
        }

        @Test
        fun `sorted models order by category, then by name ignoring case`() {
            // ----- Arrange -----
            val rows = listOf(
                row(
                    name = "zesty",
                    category = TagCategory.OTHER,
                ),
                row(
                    name = "Bleak",
                    category = TagCategory.MOOD,
                ),
                row(
                    name = "anxious",
                    category = TagCategory.MOOD,
                ),
            )

            // ----- Act -----
            val result = rows.toSortedModels()

            // ----- Assert -----
            result.map { it.name } shouldBe listOf(
                "anxious",
                "Bleak",
                "zesty",
            )
        }
    }
}
