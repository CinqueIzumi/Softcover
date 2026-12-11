package nl.rhaydus.softcover.feature.library.presentation.state

import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentSetOf
import nl.rhaydus.softcover.core.domain.model.ShelfFilters
import nl.rhaydus.softcover.core.domain.model.Tag
import nl.rhaydus.softcover.core.domain.model.TagCategory
import nl.rhaydus.softcover.core.domain.model.UserTag
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class LibraryFiltersTest {
    // region Fixtures
    private val tagFiction = Tag(
        id = 1,
        name = "Fiction",
    )
    private val tagScifi = Tag(
        id = 2,
        name = "Sci-Fi",
    )
    private val keyFiction = HardcoverTagKey(
        id = 1,
        name = "Fiction",
    )
    private val keyScifi = HardcoverTagKey(
        id = 2,
        name = "Sci-Fi",
    )
    private val userCozy = UserTag(
        name = "cozy",
        category = TagCategory.MOOD,
    )
    private val userSlow = UserTag(
        name = "slow",
        category = TagCategory.MOOD,
    )
    private val keyCozy = UserTagKey(
        category = TagCategory.MOOD,
        name = "cozy",
    )
    // endregion
    @Nested
    inner class IsEmpty {
        @Test
        fun `returns true when all facets are at their defaults`() {
            // ----- Arrange -----
            val filters = LibraryFilters()

            // ----- Act -----
            val result = filters.isEmpty

            // ----- Assert -----
            result shouldBe true
        }

        @Test
        fun `returns false when only an excluded Hardcover tag is picked`() {
            // ----- Arrange -----
            val filters = LibraryFilters(hardcoverTags = TagSelection(excluded = persistentSetOf(keyFiction)))

            // ----- Act -----
            val result = filters.isEmpty

            // ----- Assert -----
            result shouldBe false
        }

        @Test
        fun `returns false when only an included Yours tag is picked`() {
            // ----- Arrange -----
            val filters = LibraryFilters(yourTags = TagSelection(included = persistentSetOf(keyCozy)))

            // ----- Act -----
            val result = filters.isEmpty

            // ----- Assert -----
            result shouldBe false
        }

        @Test
        fun `returns false when formats is non-empty`() {
            // ----- Arrange -----
            val filters = LibraryFilters(formats = persistentSetOf("ebook"))

            // ----- Act -----
            val result = filters.isEmpty

            // ----- Assert -----
            result shouldBe false
        }

        @Test
        fun `returns false when releaseYears is non-empty`() {
            // ----- Arrange -----
            val filters = LibraryFilters(releaseYears = persistentSetOf(2021))

            // ----- Act -----
            val result = filters.isEmpty

            // ----- Assert -----
            result shouldBe false
        }

        @Test
        fun `returns false when readYear is non-null`() {
            // ----- Arrange -----
            val filters = LibraryFilters(readYear = 2021)

            // ----- Act -----
            val result = filters.isEmpty

            // ----- Assert -----
            result shouldBe false
        }

        @Test
        fun `returns false when owned is non-null`() {
            // ----- Arrange -----
            val filters = LibraryFilters(owned = true)

            // ----- Act -----
            val result = filters.isEmpty

            // ----- Assert -----
            result shouldBe false
        }

        @Test
        fun `returns false when ratingMin is non-null`() {
            // ----- Arrange -----
            val filters = LibraryFilters(ratingMin = 3.0)

            // ----- Act -----
            val result = filters.isEmpty

            // ----- Assert -----
            result shouldBe false
        }
    }

    @Nested
    inner class ToShelfFilters {
        @Test
        fun `empty filters map to an empty ShelfFilters`() {
            // ----- Arrange -----
            val filters = LibraryFilters()

            // ----- Act -----
            val result = filters.toShelfFilters()

            // ----- Assert -----
            result shouldBe ShelfFilters()
        }

        @Test
        fun `community tag selections map to included and excluded tag ids`() {
            // ----- Arrange -----
            val filters = LibraryFilters(
                hardcoverTags = TagSelection(
                    included = persistentSetOf(keyFiction),
                    excluded = persistentSetOf(keyScifi),
                ),
            )

            // ----- Act -----
            val result = filters.toShelfFilters()

            // ----- Assert -----
            result.includedTagIds shouldBe setOf(tagFiction.id)
            result.excludedTagIds shouldBe setOf(tagScifi.id)
        }

        @Test
        fun `your tag selections map to included and excluded user tags by category and name`() {
            // ----- Arrange -----
            val filters = LibraryFilters(
                yourTags = TagSelection(
                    included = persistentSetOf(
                        UserTagKey(
                            category = TagCategory.MOOD,
                            name = "cozy",
                        ),
                    ),
                    excluded = persistentSetOf(
                        UserTagKey(
                            category = TagCategory.MOOD,
                            name = "slow",
                        ),
                    ),
                ),
            )

            // ----- Act -----
            val result = filters.toShelfFilters()

            // ----- Assert -----
            result.includedUserTags shouldBe setOf(userCozy)
            result.excludedUserTags shouldBe setOf(userSlow)
        }

        @Test
        fun `scalar facets carry over unchanged`() {
            // ----- Arrange -----
            val filters = LibraryFilters(
                formats = persistentSetOf("ebook", "audiobook"),
                releaseYears = persistentSetOf(1999, 2020),
                readYear = 2023,
                owned = false,
                ratingMin = 3.5,
            )

            // ----- Act -----
            val result = filters.toShelfFilters()

            // ----- Assert -----
            result shouldBe ShelfFilters(
                formats = setOf("ebook", "audiobook"),
                releaseYears = setOf(1999, 2020),
                readYear = 2023,
                owned = false,
                ratingMin = 3.5,
            )
        }
    }
}
