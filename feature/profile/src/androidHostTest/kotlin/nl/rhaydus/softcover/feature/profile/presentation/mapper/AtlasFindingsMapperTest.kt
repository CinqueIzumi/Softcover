package nl.rhaydus.softcover.feature.profile.presentation.mapper

import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.datetime.LocalDate
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.profile.domain.model.AuthorDemographics
import nl.rhaydus.softcover.core.profile.domain.model.AuthorshipGender
import nl.rhaydus.softcover.core.profile.domain.model.DiversityStats
import nl.rhaydus.softcover.core.profile.domain.model.GenderSlice
import nl.rhaydus.softcover.core.profile.domain.model.GenreSlice
import nl.rhaydus.softcover.core.profile.domain.model.PublicationDecades
import nl.rhaydus.softcover.core.profile.domain.model.PublicationStats
import nl.rhaydus.softcover.core.profile.domain.model.RatingsDistribution
import nl.rhaydus.softcover.core.profile.domain.model.ReadingActivity
import nl.rhaydus.softcover.core.profile.domain.model.ReadingStreak
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderRecord
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderStanding
import nl.rhaydus.softcover.core.profile.domain.model.RecommendersInRange
import nl.rhaydus.softcover.core.profile.domain.model.WrittenStats
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasContentsMark
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class AtlasFindingsMapperTest {
    private val today = LocalDate(
        2026,
        12,
        4,
    )

    private fun streak(
        start: LocalDate,
        end: LocalDate,
    ) = ReadingStreak(
        start = start,
        end = end,
    )

    @Nested
    inner class YearFinding {
        @Test
        fun `leads with a current run of two days or more`() {
            // ----- Arrange -----
            val current = streak(
                LocalDate(
                    2026,
                    11,
                    23,
                ),
                today,
            )

            val longest = streak(
                LocalDate(
                    2026,
                    1,
                    1,
                ),
                LocalDate(
                    2026,
                    2,
                    19,
                ),
            )

            // ----- Act -----
            val result = yearFinding(
                current = current,
                longest = longest,
            )

            // ----- Assert -----
            result shouldBe "12 days in a row, still going"
        }

        @Test
        fun `falls back to the longest run when today stands alone`() {
            // ----- Arrange -----
            val current = streak(
                today,
                today,
            )

            val longest = streak(
                LocalDate(
                    2026,
                    3,
                    1,
                ),
                LocalDate(
                    2026,
                    3,
                    9,
                ),
            )

            // ----- Act -----
            val result = yearFinding(
                current = current,
                longest = longest,
            )

            // ----- Assert -----
            result shouldBe "Longest run: 9 days"
        }

        @Test
        fun `speaks of a single day in the singular`() {
            // ----- Arrange -----
            val longest = streak(
                LocalDate(
                    2026,
                    3,
                    1,
                ),
                LocalDate(
                    2026,
                    3,
                    1,
                ),
            )

            // ----- Act -----
            val result = yearFinding(
                current = null,
                longest = longest,
            )

            // ----- Assert -----
            result shouldBe "Longest run: 1 day"
        }

        @Test
        fun `says so when no day was read`() {
            // ----- Arrange -----
            val noStreak: ReadingStreak? = null

            // ----- Act -----
            val result = yearFinding(
                current = noStreak,
                longest = noStreak,
            )

            // ----- Assert -----
            result shouldBe "No reading days yet"
        }
    }

    @Nested
    inner class YearMark {
        @Test
        fun `draws the six days up to today, leaving unread days empty`() {
            // ----- Arrange -----
            val activity = ReadingActivity(
                pagesByDay = mapOf(
                    LocalDate(
                        2026,
                        11,
                        29,
                    ) to 10,
                    today to 40,
                ),
                streaks = emptyList(),
            )

            // ----- Act -----
            val result = yearMark(
                activity = activity,
                current = streak(
                    today,
                    today,
                ),
                longest = null,
                today = today,
            )

            // ----- Assert -----
            result.shouldBeInstanceOf<AtlasContentsMark.Days>()
                .steps
                .map { it != null } shouldBe listOf(true, false, false, false, false, true)
        }

        @Test
        fun `draws nothing without a reading day`() {
            // ----- Arrange -----
            val activity = ReadingActivity(
                pagesByDay = emptyMap(),
                streaks = emptyList(),
            )

            // ----- Act -----
            val result = yearMark(
                activity = activity,
                current = null,
                longest = null,
                today = today,
            )

            // ----- Assert -----
            result shouldBe AtlasContentsMark.None
        }
    }

    @Nested
    inner class GenreMark {
        @Test
        fun `shows the lead genre's share`() {
            // ----- Arrange -----
            val slices = listOf(
                GenreSlice(
                    name = "Fantasy",
                    count = 14,
                    fraction = 0.37,
                ),
            )

            // ----- Act -----
            val result = genreMark(slices)

            // ----- Assert -----
            result shouldBe AtlasContentsMark.Figure("37%")
        }

        @Test
        fun `draws nothing without a genre`() {
            // ----- Arrange -----
            val slices = emptyList<GenreSlice>()

            // ----- Act -----
            val result = genreMark(slices)

            // ----- Assert -----
            result shouldBe AtlasContentsMark.None
        }
    }

    @Nested
    inner class Ratings {
        @Test
        fun `states the average to one decimal`() {
            // ----- Arrange -----
            val rated = RatingsDistribution(
                average = 4.26,
                totalRatings = 12,
            )

            // ----- Act -----
            val result = ratingsFinding(rated) to ratingsMark(rated)

            // ----- Assert -----
            result shouldBe ("Averaging 4.3 stars" to AtlasContentsMark.Rating("4.3"))
        }

        @Test
        fun `says so without a rating`() {
            // ----- Arrange -----
            val unrated = RatingsDistribution()

            // ----- Act -----
            val result = ratingsFinding(unrated) to ratingsMark(unrated)

            // ----- Assert -----
            result shouldBe ("No ratings yet" to AtlasContentsMark.None)
        }
    }

    @Nested
    inner class ReadingList {
        @Test
        fun `sets read against added, the larger at full length`() {
            // ----- Arrange -----
            val read = 38
            val added = 19

            // ----- Act -----
            val result = readingListFinding(
                read = read,
                added = added,
            ) to readingListMark(
                read = read,
                added = added,
            )

            // ----- Assert -----
            result shouldBe (
                "You read 38 and added 19" to AtlasContentsMark.TwoBars(
                    first = 1f,
                    second = 0.5f,
                )
            )
        }

        @Test
        fun `says so when nothing was read or added`() {
            // ----- Arrange -----
            val none = 0

            // ----- Act -----
            val result = readingListFinding(
                read = none,
                added = none,
            ) to readingListMark(
                read = none,
                added = none,
            )

            // ----- Assert -----
            result shouldBe ("Nothing added or read yet" to AtlasContentsMark.None)
        }
    }

    @Nested
    inner class Words {
        private fun written(
            reviews: Int = 0,
            quotes: Int = 0,
            quotedBooks: Int = 0,
        ) = WrittenStats(
            reviewCount = reviews,
            reviewWordCount = 0,
            quoteCount = quotes,
            quotedBookCount = quotedBooks,
            mostQuoted = null,
        )

        @Test
        fun `leads with quotes`() {
            // ----- Arrange -----
            val stats = written(
                reviews = 4,
                quotes = 61,
                quotedBooks = 19,
            )

            // ----- Act -----
            val result = wordsFinding(stats)

            // ----- Assert -----
            result shouldBe "61 lines kept from 19 books"
        }

        @Test
        fun `speaks of one quote from one book in the singular`() {
            // ----- Arrange -----
            val stats = written(
                quotes = 1,
                quotedBooks = 1,
            )

            // ----- Act -----
            val result = wordsFinding(stats)

            // ----- Assert -----
            result shouldBe "1 line kept from 1 book"
        }

        @Test
        fun `falls back to reviews without a quote`() {
            // ----- Arrange -----
            val stats = listOf(1, 3).map { written(reviews = it) }

            // ----- Act -----
            val result = stats.map { wordsFinding(it) }

            // ----- Assert -----
            result shouldBe listOf("1 review written", "3 reviews written")
        }

        @Test
        fun `says so when nothing was written`() {
            // ----- Arrange -----
            val stats = written()

            // ----- Act -----
            val result = wordsFinding(stats) to wordsMark(stats)

            // ----- Assert -----
            result shouldBe ("Nothing written yet" to AtlasContentsMark.None)
        }
    }

    @Nested
    inner class RecommendersFinding {
        private fun standing(
            name: String,
            read: Int,
            averageRating: Double?,
        ) = RecommenderStanding(
            recommender = Recommender(
                id = name.hashCode().toLong(),
                name = name,
                note = null,
            ),
            record = RecommenderRecord(
                recommended = read,
                read = read,
                averageRating = averageRating,
                stillOnYourList = 0,
            ),
        )

        private fun inRange(vararg people: RecommenderStanding) = RecommendersInRange(
            baseCount = 0,
            recommendedBookCount = people.sumOf { it.record.recommended },
            hasAnyRecommendation = people.isNotEmpty(),
            people = people.toList(),
        )

        @Test
        fun `names the best-rated recommender with two picks read`() {
            // ----- Arrange -----
            val recommenders = inRange(
                standing(
                    "Ada",
                    read = 1,
                    averageRating = 5.0,
                ),
                standing(
                    "Sam",
                    read = 3,
                    averageRating = 4.5,
                ),
                standing(
                    "Kim",
                    read = 4,
                    averageRating = 3.0,
                ),
            )

            // ----- Act -----
            val result = recommendersFinding(recommenders)

            // ----- Assert -----
            result shouldBe "Sam's picks land most often"
        }

        @Test
        fun `breaks a tie on more picks read`() {
            // ----- Arrange -----
            val recommenders = inRange(
                standing(
                    "Sam",
                    read = 2,
                    averageRating = 4.0,
                ),
                standing(
                    "Kim",
                    read = 5,
                    averageRating = 4.0,
                ),
            )

            // ----- Act -----
            val result = recommendersFinding(recommenders)

            // ----- Assert -----
            result shouldBe "Kim's picks land most often"
        }

        @Test
        fun `says too few were read when nobody qualifies`() {
            // ----- Arrange -----
            val recommenders = inRange(
                standing(
                    "Ada",
                    read = 1,
                    averageRating = 5.0,
                ),
            )

            // ----- Act -----
            val result = recommendersFinding(recommenders)

            // ----- Assert -----
            result shouldBe "Too few picks read to say"
        }

        @Test
        fun `says so without a recommendation`() {
            // ----- Arrange -----
            val recommenders = inRange()

            // ----- Act -----
            val result = recommendersFinding(recommenders)

            // ----- Assert -----
            result shouldBe "No recommendations yet"
        }
    }

    @Nested
    inner class Diversity {
        private fun stats(
            women: Int = 0,
            men: Int = 0,
            booksByDecade: Map<Int, Int> = emptyMap(),
        ) = DiversityStats(
            authorDemographics = AuthorDemographics(
                genderSlices = listOf(
                    GenderSlice(
                        gender = AuthorshipGender.Female,
                        count = women,
                        fraction = 0.0,
                    ),
                    GenderSlice(
                        gender = AuthorshipGender.Male,
                        count = men,
                        fraction = 0.0,
                    ),
                ).filter { it.count > 0 },
                knownGenderCount = women + men,
            ),
            publication = PublicationStats(decades = PublicationDecades(booksByDecade = booksByDecade)),
        )

        @Test
        fun `joins the gender and century halves`() {
            // ----- Arrange -----
            val stats = stats(
                women = 7,
                men = 5,
                booksByDecade = mapOf(
                    2010 to 6,
                    2020 to 3,
                    1990 to 4,
                ),
            )

            // ----- Act -----
            val result = diversityFinding(stats) to diversityMark(stats)

            // ----- Assert -----
            result shouldBe ("Mostly women, mostly this century" to AtlasContentsMark.Figure("58%"))
        }

        @Test
        fun `names last century and earlier ones`() {
            // ----- Arrange -----
            val decades = listOf(1960, 1850).map { decade -> stats(booksByDecade = mapOf(decade to 2)) }

            // ----- Act -----
            val result = decades.map { diversityFinding(it) }

            // ----- Assert -----
            result shouldBe listOf("Mostly last century", "Mostly the 1800s")
        }

        @Test
        fun `drops a half that ties`() {
            // ----- Arrange -----
            val stats = stats(
                women = 3,
                men = 3,
                booksByDecade = mapOf(2000 to 2),
            )

            // ----- Act -----
            val result = diversityFinding(stats) to diversityMark(stats)

            // ----- Assert -----
            result shouldBe ("Mostly this century" to AtlasContentsMark.None)
        }

        @Test
        fun `says so without author or year detail`() {
            // ----- Arrange -----
            val stats = stats()

            // ----- Act -----
            val result = diversityFinding(stats)

            // ----- Assert -----
            result shouldBe "Not enough detail yet"
        }
    }
}
