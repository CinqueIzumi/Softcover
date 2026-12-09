package nl.rhaydus.softcover.core.profile.domain.mapper

import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import nl.rhaydus.softcover.core.domain.model.BookMood
import nl.rhaydus.softcover.core.domain.model.BookTraits
import nl.rhaydus.softcover.core.domain.model.Mood
import nl.rhaydus.softcover.core.domain.model.MoodWord
import nl.rhaydus.softcover.core.domain.model.Pace
import nl.rhaydus.softcover.core.domain.model.StatsBook
import nl.rhaydus.softcover.core.domain.model.StatsRange
import nl.rhaydus.softcover.core.profile.domain.model.BookKind
import nl.rhaydus.softcover.core.profile.domain.model.RatingsAgainstTraits
import nl.rhaydus.softcover.core.profile.domain.model.TraitRating
import nl.rhaydus.softcover.core.profile.domain.model.TraitRatings
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class RatingsAgainstTraitsMapperTest {
    private val bounded = StatsRange.Bounded(
        start = LocalDate(
            2026,
            1,
            1,
        ),
        endInclusive = LocalDate(
            2026,
            12,
            31,
        ),
    )

    private fun rated(
        id: Int,
        rating: Double?,
        finishedAt: String? = "2026-03-01",
    ): StatsBook = readStatsBook(
        id = id,
        finishedAt = finishedAt,
        rating = rating,
    )

    private fun List<StatsBook>.toRatings(
        range: StatsRange = bounded,
        traitsByBookId: Map<Int, BookTraits> = emptyMap(),
        moodsByBookId: Map<Int, List<BookMood>> = emptyMap(),
    ): RatingsAgainstTraits = toRatingsAgainstTraits(
        range = range,
        traitsByBookId = traitsByBookId,
        moodsByBookId = moodsByBookId,
    )

    private fun paceOf(
        id: Int,
        pace: Pace,
    ) = id to BookTraits(
        bookId = id,
        pace = pace,
    )

    private fun balanceOf(
        id: Int,
        balance: Int,
    ) = id to BookTraits(
        bookId = id,
        plotCharacterBalance = balance,
    )

    private fun mood(word: MoodWord) = BookMood(word = word)

    private fun preset(mood: Mood) = MoodWord.Preset(mood)

    @Nested
    inner class Population {
        @Test
        fun `ignores unrated books and books finished outside the range`() {
            // ----- Arrange -----
            val books = listOf(
                rated(
                    id = 1,
                    rating = 4.0,
                ),
                rated(
                    id = 2,
                    rating = 4.0,
                ),
                rated(
                    id = 3,
                    rating = 4.0,
                ),
                rated(
                    id = 4,
                    rating = null,
                ),
                rated(
                    id = 5,
                    rating = 1.0,
                    finishedAt = "2025-03-01",
                ),
                rated(
                    id = 6,
                    rating = 1.0,
                    finishedAt = null,
                ),
            )

            val traits = (1..6).associate {
                paceOf(
                    it,
                    Pace.FAST,
                )
            }

            // ----- Act -----
            val result = books.toRatings(traitsByBookId = traits)

            // ----- Assert -----
            result.ratedAndGraded shouldBe 3

            result.paces shouldBe TraitRatings(
                groups = listOf(
                    TraitRating(
                        trait = Pace.FAST,
                        bookCount = 3,
                        averageTenths = 40,
                    ),
                ),
                leftOut = emptyList(),
            )
        }

        @Test
        fun `counts a rated book without a finish date when the range is unbounded`() {
            // ----- Arrange -----
            val books = listOf(
                rated(
                    id = 1,
                    rating = 3.0,
                    finishedAt = null,
                ),
            )

            // ----- Act -----
            val result = books.toRatings(
                range = StatsRange.Unbounded,
                traitsByBookId = mapOf(
                    paceOf(
                        1,
                        Pace.SLOW,
                    ),
                ),
            )

            // ----- Assert -----
            result.ratedAndGraded shouldBe 1
        }

        @Test
        fun `counts a book that appears twice once`() {
            // ----- Arrange -----
            val book = rated(
                id = 1,
                rating = 4.0,
            )

            // ----- Act -----
            val result = listOf(book, book).toRatings(
                traitsByBookId = mapOf(
                    paceOf(
                        1,
                        Pace.SLOW,
                    ),
                ),
            )

            // ----- Assert -----
            result.ratedAndGraded shouldBe 1
            result.paces.leftOut.map { it.trait } shouldBe listOf(Pace.SLOW)
        }

        @Test
        fun `counts a rated book as graded only when it has a balance, a pace or a mood`() {
            // ----- Arrange -----
            val books = (1..5).map {
                rated(
                    id = it,
                    rating = 4.0,
                )
            }

            val traits = mapOf(
                balanceOf(
                    1,
                    50,
                ),
                paceOf(
                    2,
                    Pace.FAST,
                ),
                4 to BookTraits(bookId = 4),
            )

            val moods = mapOf(3 to listOf(mood(preset(Mood.Dark))))

            // ----- Act -----
            val result = books.toRatings(
                traitsByBookId = traits,
                moodsByBookId = moods,
            )

            // ----- Assert -----
            result.ratedAndGraded shouldBe 3
        }
    }

    @Nested
    inner class Kinds {
        @Test
        fun `groups plot and character books at the thresholds and leaves mix out entirely`() {
            // ----- Arrange -----
            val balances = listOf(40, 40, 40, 41, 50, 59, 60, 60, 60)

            val books = balances.indices.map {
                rated(
                    id = it + 1,
                    rating = if (balances[it] < 41) 5.0 else 3.0,
                )
            }

            val traits = balances.withIndex().associate { (index, balance) ->
                balanceOf(
                    index + 1,
                    balance,
                )
            }

            // ----- Act -----
            val kinds = books.toRatings(traitsByBookId = traits).kinds

            // ----- Assert -----
            kinds.groups.toSet() shouldBe setOf(
                TraitRating(
                    trait = BookKind.CHARACTER,
                    bookCount = 3,
                    averageTenths = 30,
                ),
                TraitRating(
                    trait = BookKind.PLOT,
                    bookCount = 3,
                    averageTenths = 50,
                ),
            )

            kinds.leftOut shouldBe emptyList()
        }

        @Test
        fun `lists a kind with fewer than three books as left out`() {
            // ----- Arrange -----
            val books = (1..4).map {
                rated(
                    id = it,
                    rating = 4.0,
                )
            }

            val traits = mapOf(
                balanceOf(
                    1,
                    10,
                ),
                balanceOf(
                    2,
                    10,
                ),
                balanceOf(
                    3,
                    90,
                ),
                balanceOf(
                    4,
                    90,
                ),
            )

            // ----- Act -----
            val kinds = books.toRatings(traitsByBookId = traits).kinds

            // ----- Assert -----
            kinds.groups shouldBe emptyList()

            kinds.leftOut.toSet() shouldBe setOf(
                TraitRating(
                    trait = BookKind.PLOT,
                    bookCount = 2,
                    averageTenths = 40,
                ),
                TraitRating(
                    trait = BookKind.CHARACTER,
                    bookCount = 2,
                    averageTenths = 40,
                ),
            )
        }
    }

    @Nested
    inner class Paces {
        private fun tenthsOf(ratings: List<Double>): Int {
            val books = ratings.indices.map {
                rated(
                    id = it + 1,
                    rating = ratings[it],
                )
            }

            val traits = ratings.indices.associate {
                paceOf(
                    it + 1,
                    Pace.FAST,
                )
            }

            return books.toRatings(traitsByBookId = traits).paces.groups.single().averageTenths
        }

        @Test
        fun `keeps a pace with three books as a group and a pace with two as left out`() {
            // ----- Arrange -----
            val books = (1..5).map {
                rated(
                    id = it,
                    rating = 4.0,
                )
            }

            val traits = (1..3).associate {
                paceOf(
                    it,
                    Pace.FAST,
                )
            } +
                (4..5).associate {
                    paceOf(
                        it,
                        Pace.SLOW,
                    )
                }

            // ----- Act -----
            val paces = books.toRatings(traitsByBookId = traits).paces

            // ----- Assert -----
            paces shouldBe TraitRatings(
                groups = listOf(
                    TraitRating(
                        trait = Pace.FAST,
                        bookCount = 3,
                        averageTenths = 40,
                    ),
                ),
                leftOut = listOf(
                    TraitRating(
                        trait = Pace.SLOW,
                        bookCount = 2,
                        averageTenths = 40,
                    ),
                ),
            )
        }

        @Test
        fun `rounds an average of exactly half a tenth up`() {
            // ----- Arrange -----
            val ratings = List(9) { 3.5 } + 3.0

            // ----- Act -----
            val tenths = tenthsOf(ratings)

            // ----- Assert -----
            tenths shouldBe 35
        }

        @Test
        fun `rounds an average just under half a tenth down`() {
            // ----- Arrange -----
            val ratings = List(22) { 3.5 } + List(3) { 3.0 }

            // ----- Act -----
            val tenths = tenthsOf(ratings)

            // ----- Assert -----
            tenths shouldBe 34
        }

        @Test
        fun `rounds an average that binary floating point would put just under half a tenth up`() {
            // ----- Arrange -----
            val ratings = List(14) { 1.0 } + List(6) { 1.5 }

            // ----- Act -----
            val tenths = tenthsOf(ratings)

            // ----- Assert -----
            tenths shouldBe 12
        }

        @Test
        fun `rounds a repeating average to the nearest tenth`() {
            // ----- Arrange -----
            val ratings = listOf(3.0, 3.0, 3.5)

            // ----- Act -----
            val tenths = tenthsOf(ratings)

            // ----- Assert -----
            tenths shouldBe 32
        }
    }

    @Nested
    inner class Moods {
        private fun booksWith(
            ratings: List<Double>,
            words: List<List<MoodWord>>,
        ): RatingsAgainstTraits {
            val books = ratings.indices.map {
                rated(
                    id = it + 1,
                    rating = ratings[it],
                )
            }

            val moods = words.withIndex().associate { (index, bookWords) ->
                index + 1 to bookWords.map { mood(it) }
            }

            return books.toRatings(moodsByBookId = moods)
        }

        @Test
        fun `keeps every mood on three or more books without capping the count`() {
            // ----- Arrange -----
            val all = listOf(Mood.Tense, Mood.Hopeful, Mood.Funny, Mood.Sad, Mood.Reflective, Mood.Dark)
            val ratings = all.flatMap { List(3) { 4.0 } }
            val words = all.flatMap { mood -> List(3) { listOf(preset(mood)) } }

            // ----- Act -----
            val moods = booksWith(
                ratings,
                words,
            ).moods

            // ----- Assert -----
            moods.groups.map { it.trait }.toSet() shouldBe all.map { preset(it) }.toSet()
            moods.leftOut shouldBe emptyList()
        }

        @Test
        fun `leaves out a mood on fewer than three books`() {
            // ----- Arrange -----
            val ratings = listOf(4.0, 4.0, 4.0, 4.0)

            val words = listOf(
                listOf(preset(Mood.Dark), preset(Mood.Cosy)),
                listOf(preset(Mood.Dark), preset(Mood.Cosy)),
                listOf(preset(Mood.Dark)),
                listOf(MoodWord.Own("wistful")),
            )

            // ----- Act -----
            val moods = booksWith(
                ratings,
                words,
            ).moods

            // ----- Assert -----
            moods shouldBe TraitRatings(
                groups = listOf(
                    TraitRating(
                        trait = preset(Mood.Dark),
                        bookCount = 3,
                        averageTenths = 40,
                    ),
                ),
                leftOut = listOf(
                    TraitRating(
                        trait = preset(Mood.Cosy),
                        bookCount = 2,
                        averageTenths = 40,
                    ),
                    TraitRating(
                        trait = MoodWord.Own("wistful"),
                        bookCount = 1,
                        averageTenths = 40,
                    ),
                ),
            )
        }

        @Test
        fun `pools own words that match a preset or each other ignoring case and whitespace`() {
            // ----- Arrange -----
            val ratings = listOf(4.0, 4.0, 4.0, 2.0, 2.0, 2.0)

            val words = listOf(
                listOf(preset(Mood.Hopeful)),
                listOf(MoodWord.Own(" HOPEFUL ")),
                listOf(MoodWord.Own("hopeful")),
                listOf(MoodWord.Own("Wistful")),
                listOf(MoodWord.Own("wistful")),
                listOf(MoodWord.Own("Wistful")),
            )

            // ----- Act -----
            val moods = booksWith(
                ratings,
                words,
            ).moods

            // ----- Assert -----
            moods.groups shouldBe listOf(
                TraitRating(
                    trait = preset(Mood.Hopeful),
                    bookCount = 3,
                    averageTenths = 40,
                ),
                TraitRating(
                    trait = MoodWord.Own("Wistful"),
                    bookCount = 3,
                    averageTenths = 20,
                ),
            )
        }

        @Test
        fun `counts a mood once per book even when the book repeats it`() {
            // ----- Arrange -----
            val ratings = listOf(4.0, 4.0)

            val words = listOf(
                listOf(preset(Mood.Dark), MoodWord.Own("dark")),
                listOf(preset(Mood.Dark)),
            )

            // ----- Act -----
            val moods = booksWith(
                ratings,
                words,
            ).moods

            // ----- Assert -----
            moods.groups shouldBe emptyList()

            moods.leftOut shouldBe listOf(
                TraitRating(
                    trait = preset(Mood.Dark),
                    bookCount = 2,
                    averageTenths = 40,
                ),
            )
        }
    }
}
