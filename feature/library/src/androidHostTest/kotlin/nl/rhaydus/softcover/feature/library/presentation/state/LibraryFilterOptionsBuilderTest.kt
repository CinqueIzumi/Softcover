package nl.rhaydus.softcover.feature.library.presentation.state

import io.kotest.matchers.shouldBe
import nl.rhaydus.softcover.core.domain.model.ShelfFacets
import nl.rhaydus.softcover.core.domain.model.Tag
import nl.rhaydus.softcover.core.domain.model.TagCategory
import nl.rhaydus.softcover.core.domain.model.UserTag
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class LibraryFilterOptionsBuilderTest {
    private fun facets(
        tags: List<Tag> = emptyList(),
        userTags: List<UserTag> = emptyList(),
        formats: List<String> = emptyList(),
        releaseYears: List<Int> = emptyList(),
        readYears: List<Int> = emptyList(),
        hasOwned: Boolean = false,
        maxRating: Double = 0.0,
    ) = ShelfFacets(
        tags = tags,
        userTags = userTags,
        formats = formats,
        releaseYears = releaseYears,
        readYears = readYears,
        hasOwned = hasOwned,
        maxRating = maxRating,
        hasInProgress = false,
        hasFinished = false,
        hasDeadline = false,
    )

    private fun tag(
        id: Int,
        name: String,
        count: Int,
        category: TagCategory = TagCategory.GENRE,
    ) = Tag(
        id = id,
        name = name,
        category = category,
        count = count,
    )

    private fun userTag(
        name: String,
        count: Int,
        category: TagCategory = TagCategory.MOOD,
    ) = UserTag(
        name = name,
        category = category,
        count = count,
    )

    @Nested
    inner class CommunityTags {
        @Test
        fun `sorts by count descending`() {
            // ----- Arrange -----
            val shelfFacets = facets(
                tags = listOf(
                    tag(
                        id = 1,
                        name = "Fiction",
                        count = 1,
                    ),
                    tag(
                        id = 2,
                        name = "Sci-Fi",
                        count = 5,
                    ),
                    tag(
                        id = 3,
                        name = "Horror",
                        count = 3,
                    ),
                ),
            )

            // ----- Act -----
            val result = shelfFacets.toFilterOptions()

            // ----- Assert -----
            result.hardcoverTags.map { it.key.id to it.count } shouldBe listOf(
                2 to 5,
                3 to 3,
                1 to 1,
            )
        }

        @Test
        fun `breaks count ties by lowercase name`() {
            // ----- Arrange -----
            val shelfFacets = facets(
                tags = listOf(
                    tag(
                        id = 1,
                        name = "zombies",
                        count = 2,
                    ),
                    tag(
                        id = 2,
                        name = "Adventure",
                        count = 2,
                    ),
                    tag(
                        id = 3,
                        name = "mystery",
                        count = 2,
                    ),
                ),
            )

            // ----- Act -----
            val result = shelfFacets.toFilterOptions()

            // ----- Assert -----
            result.hardcoverTags.map { it.key.name } shouldBe listOf("Adventure", "mystery", "zombies")
        }

        @Test
        fun `keeps each tag's id, name, category and count on its option`() {
            // ----- Arrange -----
            val shelfFacets = facets(
                tags = listOf(
                    tag(
                        id = 9,
                        name = "Cozy",
                        count = 4,
                        category = TagCategory.MOOD,
                    ),
                ),
            )

            // ----- Act -----
            val result = shelfFacets.toFilterOptions()

            // ----- Assert -----
            result.hardcoverTags shouldBe listOf(
                LibraryTagOption(
                    key = HardcoverTagKey(
                        id = 9,
                        name = "Cozy",
                    ),
                    category = TagCategory.MOOD,
                    count = 4,
                ),
            )
        }

        @Test
        fun `no tags yield no options`() {
            // ----- Arrange -----
            val shelfFacets = facets()

            // ----- Act -----
            val result = shelfFacets.toFilterOptions()

            // ----- Assert -----
            result.hardcoverTags shouldBe emptyList()
            result.yourTags shouldBe emptyList()
        }
    }

    @Nested
    inner class YourTags {
        @Test
        fun `sorts by count descending then lowercase name, keyed by category and name`() {
            // ----- Arrange -----
            val shelfFacets = facets(
                userTags = listOf(
                    userTag(
                        name = "slow",
                        count = 1,
                    ),
                    userTag(
                        name = "Cozy",
                        count = 3,
                    ),
                    userTag(
                        name = "bleak",
                        count = 3,
                    ),
                ),
            )

            // ----- Act -----
            val result = shelfFacets.toFilterOptions()

            // ----- Assert -----
            result.yourTags.map { it.key } shouldBe listOf(
                UserTagKey(
                    category = TagCategory.MOOD,
                    name = "bleak",
                ),
                UserTagKey(
                    category = TagCategory.MOOD,
                    name = "Cozy",
                ),
                UserTagKey(
                    category = TagCategory.MOOD,
                    name = "slow",
                ),
            )
        }
    }

    @Nested
    inner class RatingBuckets {
        @Test
        fun `keeps only the buckets at or below the max rating`() {
            // ----- Arrange -----
            val shelfFacets = facets(maxRating = 4.2)

            // ----- Act -----
            val result = shelfFacets.toFilterOptions()

            // ----- Assert -----
            result.ratingBuckets shouldBe listOf(4.0, 3.5, 3.0)
        }

        @Test
        fun `a max rating exactly on a bucket includes that bucket`() {
            // ----- Arrange -----
            val shelfFacets = facets(maxRating = 4.5)

            // ----- Act -----
            val result = shelfFacets.toFilterOptions()

            // ----- Assert -----
            result.ratingBuckets shouldBe listOf(4.5, 4.0, 3.5, 3.0)
        }

        @Test
        fun `a max rating below the lowest bucket yields none`() {
            // ----- Arrange -----
            val shelfFacets = facets(maxRating = 2.9)

            // ----- Act -----
            val result = shelfFacets.toFilterOptions()

            // ----- Assert -----
            result.ratingBuckets shouldBe emptyList()
        }

        @Test
        fun `a zero max rating yields none`() {
            // ----- Arrange -----
            val shelfFacets = facets(maxRating = 0.0)

            // ----- Act -----
            val result = shelfFacets.toFilterOptions()

            // ----- Assert -----
            result.ratingBuckets shouldBe emptyList()
        }
    }

    @Nested
    inner class PassThrough {
        @Test
        fun `supportsOwnedFilter mirrors hasOwned`() {
            // ----- Arrange -----
            val ownedFacets = facets(hasOwned = true)
            val notOwnedFacets = facets(hasOwned = false)

            // ----- Act -----
            val owned = ownedFacets.toFilterOptions()
            val notOwned = notOwnedFacets.toFilterOptions()

            // ----- Assert -----
            owned.supportsOwnedFilter shouldBe true
            notOwned.supportsOwnedFilter shouldBe false
        }

        @Test
        fun `formats, release years and read years are passed through in the facets' order`() {
            // ----- Arrange -----
            val shelfFacets = facets(
                formats = listOf("ebook", "audiobook"),
                releaseYears = listOf(2024, 1999),
                readYears = listOf(2023, 2021),
            )

            // ----- Act -----
            val result = shelfFacets.toFilterOptions()

            // ----- Assert -----
            result.formats shouldBe listOf("ebook", "audiobook")
            result.releaseYears shouldBe listOf(2024, 1999)
            result.readYears shouldBe listOf(2023, 2021)
        }
    }
}
