package nl.rhaydus.softcover.feature.profile.presentation.mapper

import io.kotest.matchers.shouldBe
import nl.rhaydus.softcover.core.component.chart.ChartTone
import nl.rhaydus.softcover.core.domain.model.MoodWord
import nl.rhaydus.softcover.core.domain.model.Pace
import nl.rhaydus.softcover.core.profile.domain.model.BookKind
import nl.rhaydus.softcover.core.profile.domain.model.RatingsAgainstTraits
import nl.rhaydus.softcover.core.profile.domain.model.RatingsDistribution
import nl.rhaydus.softcover.core.profile.domain.model.TraitRating
import nl.rhaydus.softcover.core.profile.domain.model.TraitRatings
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class YourRatingsMapperTest {
    private fun <T> ratings(
        groups: List<TraitRating<T>> = emptyList(),
        leftOut: List<TraitRating<T>> = emptyList(),
    ) = TraitRatings(
        groups = groups,
        leftOut = leftOut,
    )

    private fun traits(
        ratedAndGraded: Int = 0,
        kinds: TraitRatings<BookKind> = ratings(),
        paces: TraitRatings<Pace> = ratings(),
        moods: TraitRatings<MoodWord> = ratings(),
    ) = RatingsAgainstTraits(
        ratedAndGraded = ratedAndGraded,
        kinds = kinds,
        paces = paces,
        moods = moods,
    )

    private fun <T> rating(
        trait: T,
        tenths: Int,
        books: Int = 5,
    ) = TraitRating(
        trait = trait,
        bookCount = books,
        averageTenths = tenths,
    )

    private fun <T> sitsOut(
        trait: T,
        books: Int = 1,
    ) = rating(
        trait = trait,
        tenths = 0,
        books = books,
    )

    @Nested
    inner class RatingsAverageTileUiModel {
        @Test
        fun `null ratings yield the masked stand-in`() {
            // ----- Arrange -----
            val ratings: RatingsDistribution? = null

            // ----- Act -----
            val result = ratingsAverageTileUiModel(ratings)

            // ----- Assert -----
            result.stat?.isLoading shouldBe true
        }

        @Test
        fun `loaded ratings carry the average and the book count`() {
            // ----- Arrange -----
            val ratings = RatingsDistribution(
                average = 4.2,
                totalRatings = 1234,
            )

            // ----- Act -----
            val result = ratingsAverageTileUiModel(ratings)

            // ----- Assert -----
            result.stat?.isLoading shouldBe false
            result.stat?.value shouldBe 4.2
        }
    }

    @Nested
    inner class RatingsAverageTileCaption {
        @Test
        fun `a single rating uses the singular`() {
            // ----- Arrange -----
            val totalRatings = 1

            // ----- Act -----
            val result = ratingsAverageTileCaption(totalRatings = totalRatings)

            // ----- Assert -----
            result shouldBe "average across 1 book"
        }

        @Test
        fun `many ratings use the plural`() {
            // ----- Arrange -----
            val totalRatings = 12

            // ----- Act -----
            val result = ratingsAverageTileCaption(totalRatings = totalRatings)

            // ----- Assert -----
            result shouldBe "average across 12 books"
        }
    }

    @Nested
    inner class YourRatingsUiModel {
        @Test
        fun `null traits yield the masked stand-in`() {
            // ----- Arrange -----
            val traits: RatingsAgainstTraits? = null

            // ----- Act -----
            val result = yourRatingsUiModel(traits)

            // ----- Assert -----
            result.isLoading shouldBe true
            result.kind.cells.map { it.stat.isLoading } shouldBe listOf(true, true)
            result.pace.bars.isLoading shouldBe true
            result.mood.bars.isLoading shouldBe true
        }

        @Test
        fun `every block with no groups still yields its empty line`() {
            // ----- Arrange -----
            val traits = traits()

            // ----- Act -----
            val result = yourRatingsUiModel(traits)

            // ----- Assert -----
            listOf(result.kind.emptyLine, result.pace.emptyLine, result.mood.emptyLine)
                .map { it.isNullOrBlank().not() } shouldBe listOf(true, true, true)
        }

        @Test
        fun `blocks with groups have no empty line`() {
            // ----- Arrange -----
            val traits = traits(
                kinds = ratings(
                    listOf(
                        rating(
                            BookKind.PLOT,
                            40,
                        ),
                    ),
                ),
                paces = ratings(
                    listOf(
                        rating(
                            Pace.FAST,
                            40,
                        ),
                    ),
                ),
                moods = ratings(
                    listOf(
                        rating(
                            MoodWord.Own("Cosy"),
                            40,
                        ),
                    ),
                ),
            )

            // ----- Act -----
            val result = yourRatingsUiModel(traits)

            // ----- Assert -----
            listOf(result.kind.emptyLine, result.pace.emptyLine, result.mood.emptyLine) shouldBe
                listOf(null, null, null)
        }
    }

    @Nested
    inner class KindBlock {
        @Test
        fun `cells follow the fixed kind order whatever the input order`() {
            // ----- Arrange -----
            val traits = traits(
                kinds = ratings(
                    listOf(
                        rating(
                            trait = BookKind.PLOT,
                            tenths = 40,
                        ),
                        rating(
                            trait = BookKind.CHARACTER,
                            tenths = 30,
                        ),
                    ),
                ),
            )

            // ----- Act -----
            val result = yourRatingsUiModel(traits).kind

            // ----- Assert -----
            result.cells.map { it.isLead } shouldBe listOf(false, true)
        }

        @Test
        fun `left out kinds are named with the one with more books first`() {
            // ----- Arrange -----
            val traits = traits(
                kinds = ratings<BookKind>(
                    leftOut = listOf(
                        sitsOut(
                            trait = BookKind.CHARACTER,
                            books = 1,
                        ),
                        sitsOut(
                            trait = BookKind.PLOT,
                            books = 2,
                        ),
                    ),
                ),
            )

            // ----- Act -----
            val result = yourRatingsUiModel(traits).kind

            // ----- Assert -----
            result.footnote shouldBe
                "Plot-driven and Character-driven have fewer than three books each, so they sit out."
        }

        @Test
        fun `a tie on the tenths mutes neither cell`() {
            // ----- Arrange -----
            val traits = traits(
                kinds = ratings(
                    listOf(
                        rating(
                            BookKind.CHARACTER,
                            42,
                        ),
                        rating(
                            BookKind.PLOT,
                            42,
                        ),
                    ),
                ),
            )

            // ----- Act -----
            val result = yourRatingsUiModel(traits).kind

            // ----- Assert -----
            result.cells.map { it.isLead } shouldBe listOf(true, true)
        }

        @Test
        fun `only the higher cell leads when the rounded values differ`() {
            // ----- Arrange -----
            val traits = traits(
                kinds = ratings(
                    listOf(
                        rating(
                            BookKind.CHARACTER,
                            40,
                        ),
                        rating(
                            BookKind.PLOT,
                            43,
                        ),
                    ),
                ),
            )

            // ----- Act -----
            val result = yourRatingsUiModel(traits).kind

            // ----- Assert -----
            result.cells.map { it.isLead } shouldBe listOf(false, true)
        }

        @Test
        fun `a single qualifying kind yields one leading cell`() {
            // ----- Arrange -----
            val traits = traits(
                kinds = ratings(
                    groups = listOf(
                        rating(
                            BookKind.PLOT,
                            30,
                        ),
                    ),
                    leftOut = listOf(sitsOut(BookKind.CHARACTER)),
                ),
            )

            // ----- Act -----
            val result = yourRatingsUiModel(traits).kind

            // ----- Assert -----
            result.cells.map { it.isLead } shouldBe listOf(true)
            result.cells.single().stat.value shouldBe 3.0
        }

        @Test
        fun `cell captions use singular and plural book counts`() {
            // ----- Arrange -----
            val traits = traits(
                kinds = ratings(
                    listOf(
                        rating(
                            BookKind.CHARACTER,
                            40,
                            books = 1,
                        ),
                        rating(
                            BookKind.PLOT,
                            40,
                            books = 1200,
                        ),
                    ),
                ),
            )

            // ----- Act -----
            val result = yourRatingsUiModel(traits).kind

            // ----- Assert -----
            result.cells.map { it.caption.substringBefore(" book") } shouldBe listOf("1", "1,200")
            result.cells[0].caption shouldBe "1 book"
        }

        @Test
        fun `caption is singular for one graded book`() {
            // ----- Arrange -----
            val traits = traits(ratedAndGraded = 1)

            // ----- Act -----
            val result = yourRatingsUiModel(traits).kind

            // ----- Assert -----
            result.caption shouldBe "From the 1 book you both rated and graded."
        }

        @Test
        fun `caption is plural for many graded books`() {
            // ----- Arrange -----
            val traits = traits(ratedAndGraded = 7)

            // ----- Act -----
            val result = yourRatingsUiModel(traits).kind

            // ----- Assert -----
            result.caption shouldBe "From the 7 books you both rated and graded."
        }

        @Test
        fun `caption is empty when no book was graded`() {
            // ----- Arrange -----
            val traits = traits(ratedAndGraded = 0)

            // ----- Act -----
            val result = yourRatingsUiModel(traits).kind

            // ----- Assert -----
            result.caption shouldBe ""
        }

        @Test
        fun `one kind left out is named in the footnote`() {
            // ----- Arrange -----
            val traits = traits(kinds = ratings<BookKind>(leftOut = listOf(sitsOut(BookKind.PLOT))))

            // ----- Act -----
            val result = yourRatingsUiModel(traits).kind

            // ----- Assert -----
            result.footnote shouldBe "Plot-driven has fewer than three books, so it sits out."
        }

        @Test
        fun `two kinds left out are both named`() {
            // ----- Arrange -----
            val traits = traits(
                kinds = ratings<BookKind>(
                    leftOut = listOf(sitsOut(BookKind.CHARACTER), sitsOut(BookKind.PLOT)),
                ),
            )

            // ----- Act -----
            val result = yourRatingsUiModel(traits).kind

            // ----- Assert -----
            result.footnote shouldBe
                "Character-driven and Plot-driven have fewer than three books each, so they sit out."
        }

        @Test
        fun `no footnote when nothing is left out`() {
            // ----- Arrange -----
            val traits = traits()

            // ----- Act -----
            val result = yourRatingsUiModel(traits).kind

            // ----- Assert -----
            result.footnote shouldBe null
        }
    }

    @Nested
    inner class PaceBlock {
        @Test
        fun `rows are sorted by tenths high first`() {
            // ----- Arrange -----
            val traits = traits(
                paces = ratings(
                    listOf(
                        rating(
                            trait = Pace.SLOW,
                            tenths = 30,
                        ),
                        rating(
                            trait = Pace.FAST,
                            tenths = 45,
                        ),
                        rating(
                            trait = Pace.MODERATE,
                            tenths = 38,
                        ),
                    ),
                ),
            )

            // ----- Act -----
            val result = yourRatingsUiModel(traits).pace

            // ----- Assert -----
            result.bars.rows.map { it.label } shouldBe listOf("Fast", "Moderate", "Slow")
        }

        @Test
        fun `equal tenths put the pace with more books first`() {
            // ----- Arrange -----
            val traits = traits(
                paces = ratings(
                    listOf(
                        rating(
                            trait = Pace.FAST,
                            tenths = 40,
                            books = 3,
                        ),
                        rating(
                            trait = Pace.SLOW,
                            tenths = 40,
                            books = 9,
                        ),
                    ),
                ),
            )

            // ----- Act -----
            val result = yourRatingsUiModel(traits).pace

            // ----- Assert -----
            result.bars.rows.map { it.label } shouldBe listOf("Slow", "Fast")
        }

        @Test
        fun `equal tenths and books fall back to the shown label not the enum order`() {
            // ----- Arrange -----
            val traits = traits(
                paces = ratings(
                    listOf(
                        rating(
                            trait = Pace.SLOW,
                            tenths = 40,
                            books = 3,
                        ),
                        rating(
                            trait = Pace.FAST,
                            tenths = 40,
                            books = 3,
                        ),
                    ),
                ),
            )

            // ----- Act -----
            val result = yourRatingsUiModel(traits).pace

            // ----- Assert -----
            result.bars.rows.map { it.label } shouldBe listOf("Fast", "Slow")
        }

        @Test
        fun `left out paces are named by books then shown label`() {
            // ----- Arrange -----
            val traits = traits(
                paces = ratings<Pace>(
                    leftOut = listOf(
                        sitsOut(
                            trait = Pace.SLOW,
                            books = 2,
                        ),
                        sitsOut(
                            trait = Pace.FAST,
                            books = 2,
                        ),
                    ),
                ),
            )

            // ----- Act -----
            val result = yourRatingsUiModel(traits).pace

            // ----- Assert -----
            result.footnote shouldBe "Fast and Slow have fewer than three books each, so they sit out."
        }

        @Test
        fun `rows below the top are Fourth and the leader keeps Lead`() {
            // ----- Arrange -----
            val traits = traits(
                paces = ratings(
                    listOf(
                        rating(
                            Pace.FAST,
                            45,
                        ),
                        rating(
                            Pace.SLOW,
                            35,
                        ),
                    ),
                ),
            )

            // ----- Act -----
            val result = yourRatingsUiModel(traits).pace

            // ----- Assert -----
            result.bars.rows.map { it.tone } shouldBe listOf(ChartTone.Lead, ChartTone.Fourth)
        }

        @Test
        fun `a tie on the rounded value mutes neither row`() {
            // ----- Arrange -----
            val traits = traits(
                paces = ratings(
                    listOf(
                        rating(
                            Pace.FAST,
                            42,
                        ),
                        rating(
                            Pace.SLOW,
                            42,
                        ),
                        rating(
                            Pace.MODERATE,
                            30,
                        ),
                    ),
                ),
            )

            // ----- Act -----
            val result = yourRatingsUiModel(traits).pace

            // ----- Assert -----
            result.bars.rows.map { it.tone } shouldBe
                listOf(ChartTone.Lead, ChartTone.Lead, ChartTone.Fourth)
        }

        @Test
        fun `values show at one decimal and fill against the five star scale`() {
            // ----- Arrange -----
            val traits = traits(
                paces = ratings(
                    listOf(
                        rating(
                            Pace.FAST,
                            40,
                        ),
                    ),
                ),
            )

            // ----- Act -----
            val row = yourRatingsUiModel(traits).pace.bars.rows.single()

            // ----- Assert -----
            row.valueText shouldBe "4.0"
            row.fill shouldBe 0.8f
        }

        @Test
        fun `three paces left out are counted`() {
            // ----- Arrange -----
            val traits = traits(paces = ratings<Pace>(leftOut = listOf(sitsOut(Pace.SLOW), sitsOut(Pace.FAST), sitsOut(Pace.VARIABLE))))

            // ----- Act -----
            val result = yourRatingsUiModel(traits).pace

            // ----- Assert -----
            result.footnote shouldBe "3 paces have fewer than three books each, so they sit out."
        }

        @Test
        fun `one pace left out is named`() {
            // ----- Arrange -----
            val traits = traits(paces = ratings<Pace>(leftOut = listOf(sitsOut(Pace.SLOW))))

            // ----- Act -----
            val result = yourRatingsUiModel(traits).pace

            // ----- Assert -----
            result.footnote shouldBe "Slow has fewer than three books, so it sits out."
        }

        @Test
        fun `no footnote when no pace is left out`() {
            // ----- Arrange -----
            val traits = traits()

            // ----- Act -----
            val result = yourRatingsUiModel(traits).pace

            // ----- Assert -----
            result.footnote shouldBe null
        }
    }

    @Nested
    inner class MoodBlock {
        @Test
        fun `only the top five moods are shown and the dropped one is not footnoted`() {
            // ----- Arrange -----
            val traits = traits(
                moods = ratings(
                    listOf("A" to 30, "B" to 50, "C" to 40, "D" to 20, "E" to 45, "F" to 35).map { (word, tenths) ->
                        rating(
                            trait = MoodWord.Own(word),
                            tenths = tenths,
                        )
                    },
                ),
            )

            // ----- Act -----
            val result = yourRatingsUiModel(traits).mood

            // ----- Assert -----
            result.bars.rows.map { it.label } shouldBe listOf("B", "E", "C", "F", "A")
            result.footnote shouldBe null
        }

        @Test
        fun `rows are labelled by the mood word and muted below the top`() {
            // ----- Arrange -----
            val traits = traits(
                moods = ratings(
                    listOf(
                        rating(
                            MoodWord.Own("Cosy"),
                            46,
                        ),
                        rating(
                            MoodWord.Own("Tense"),
                            32,
                        ),
                    ),
                ),
            )

            // ----- Act -----
            val result = yourRatingsUiModel(traits).mood

            // ----- Assert -----
            result.bars.rows.map { it.label } shouldBe listOf("Cosy", "Tense")
            result.bars.rows.map { it.tone } shouldBe listOf(ChartTone.Lead, ChartTone.Fourth)
        }

        @Test
        fun `two moods left out are both named`() {
            // ----- Arrange -----
            val traits = traits(moods = ratings<MoodWord>(leftOut = listOf(sitsOut(MoodWord.Own("Cosy")), sitsOut(MoodWord.Own("Tense")))))

            // ----- Act -----
            val result = yourRatingsUiModel(traits).mood

            // ----- Assert -----
            result.footnote shouldBe "Cosy and Tense have fewer than three books each, so they sit out."
        }

        @Test
        fun `more than two moods left out are counted`() {
            // ----- Arrange -----
            val traits = traits(
                moods = ratings<MoodWord>(
                    leftOut = listOf("A", "B", "C", "D").map { sitsOut(MoodWord.Own(it)) },
                ),
            )

            // ----- Act -----
            val result = yourRatingsUiModel(traits).mood

            // ----- Assert -----
            result.footnote shouldBe "4 moods have fewer than three books each, so they sit out."
        }

        @Test
        fun `no footnote when no mood is left out`() {
            // ----- Arrange -----
            val traits = traits()

            // ----- Act -----
            val result = yourRatingsUiModel(traits).mood

            // ----- Assert -----
            result.footnote shouldBe null
        }
    }
}
