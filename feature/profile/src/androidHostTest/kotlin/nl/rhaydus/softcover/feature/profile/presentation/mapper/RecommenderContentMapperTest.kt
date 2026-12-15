package nl.rhaydus.softcover.feature.profile.presentation.mapper

import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.every
import io.mockk.mockk
import nl.rhaydus.softcover.core.component.bookcard.BookCardTrailing
import nl.rhaydus.softcover.core.component.bookcard.BookCardUiModel
import nl.rhaydus.softcover.core.component.bookcard.BookCardVariant
import nl.rhaydus.softcover.core.component.button.PillButtonContent
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.profile.domain.model.RecommendedBook
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderPage
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderRecord
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderGroup
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class RecommenderContentMapperTest {
    private fun pick(
        id: Int,
        note: String? = null,
        rating: Double? = null,
    ): RecommendedBook {
        val book = mockk<Book> {
            every {
                this@mockk.id
            } returns id

            every {
                displayTitle
            } returns "Book $id"

            every {
                authorString
            } returns "Author $id"

            every {
                currentEdition
            } returns null

            every {
                defaultEdition
            } returns null

            every {
                coverUrl
            } returns "https://example.com/$id.jpg"
        }

        return RecommendedBook(
            book = book,
            note = note,
            rating = rating,
        )
    }

    private fun picks(count: Int): List<RecommendedBook> = List(count) { pick(id = it + 1) }

    private fun page(
        relationNote: String? = null,
        record: RecommenderRecord = RecommenderRecord(
            recommended = 1,
            read = 0,
            averageRating = null,
            stillOnYourList = 1,
        ),
        stillOnYourList: List<RecommendedBook> = emptyList(),
        read: List<RecommendedBook> = emptyList(),
        didNotFinish: List<RecommendedBook> = emptyList(),
    ) = RecommenderPage(
        recommender = Recommender(
            id = 1,
            name = "Sam",
            note = relationNote,
        ),
        record = record,
        stillOnYourList = stillOnYourList,
        read = read,
        didNotFinish = didNotFinish,
    )

    private fun BookCardUiModel.row(): BookCardVariant.Row = variant.shouldBeInstanceOf<BookCardVariant.Row>()

    @Nested
    inner class RecordLine {
        @Test
        fun `reads, averages and waiting books all show`() {
            // ----- Arrange -----
            val record = RecommenderRecord(
                recommended = 12,
                read = 5,
                averageRating = 4.2,
                stillOnYourList = 7,
            )

            // ----- Act -----
            val result = record.toRecordLine()

            // ----- Assert -----
            result shouldBe "Recommended 12. Read 5, average 4.2. 7 still on your list."
        }

        @Test
        fun `read books without an average omit the average`() {
            // ----- Arrange -----
            val record = RecommenderRecord(
                recommended = 2,
                read = 2,
                averageRating = null,
                stillOnYourList = 0,
            )

            // ----- Act -----
            val result = record.toRecordLine()

            // ----- Assert -----
            result shouldBe "Recommended 2. Read 2."
        }

        @Test
        fun `nothing read omits the read clause`() {
            // ----- Arrange -----
            val record = RecommenderRecord(
                recommended = 3,
                read = 0,
                averageRating = null,
                stillOnYourList = 3,
            )

            // ----- Act -----
            val result = record.toRecordLine()

            // ----- Assert -----
            result shouldBe "Recommended 3. 3 still on your list."
        }

        @Test
        fun `a read average with nothing waiting omits the waiting clause`() {
            // ----- Arrange -----
            val record = RecommenderRecord(
                recommended = 4,
                read = 4,
                averageRating = 3.5,
                stillOnYourList = 0,
            )

            // ----- Act -----
            val result = record.toRecordLine()

            // ----- Assert -----
            result shouldBe "Recommended 4. Read 4, average 3.5."
        }

        @Test
        fun `zero picks says none are in the library`() {
            // ----- Arrange -----
            val record = RecommenderRecord(
                recommended = 0,
                read = 0,
                averageRating = null,
                stillOnYourList = 0,
            )

            // ----- Act -----
            val result = record.toRecordLine()

            // ----- Assert -----
            result shouldBe "None of their picks are in your library now."
        }
    }

    @Nested
    inner class Note {
        @Test
        fun `a relation note is trimmed and kept`() {
            // ----- Arrange -----
            val page = page(relationNote = "  my sister  ")

            // ----- Act -----
            val result = recommenderContentUiModel(
                page = page,
                expanded = emptySet(),
            )

            // ----- Assert -----
            result.note shouldBe "my sister"
        }

        @Test
        fun `a blank relation note is hidden`() {
            // ----- Arrange -----
            val page = page(relationNote = "   ")

            // ----- Act -----
            val result = recommenderContentUiModel(
                page = page,
                expanded = emptySet(),
            )

            // ----- Assert -----
            result.note.shouldBeNull()
        }

        @Test
        fun `a null relation note is hidden`() {
            // ----- Arrange -----
            val page = page(relationNote = null)

            // ----- Act -----
            val result = recommenderContentUiModel(
                page = page,
                expanded = emptySet(),
            )

            // ----- Assert -----
            result.note.shouldBeNull()
        }
    }

    @Nested
    inner class Rows {
        @Test
        fun `a pick note shows quoted, a blank one shows none`() {
            // ----- Arrange -----
            val page = page(
                stillOnYourList = listOf(
                    pick(
                        id = 1,
                        note = "  Loved it  ",
                    ),
                    pick(
                        id = 2,
                        note = "  ",
                    ),
                    pick(
                        id = 3,
                        note = null,
                    ),
                ),
            )

            // ----- Act -----
            val result = recommenderContentUiModel(
                page = page,
                expanded = emptySet(),
            )

            // ----- Assert -----
            val rows = result.groups.single().cards.map { it.row() }
            rows[0].note shouldBe "“Loved it”"
            rows[0].text.byline shouldBe "By Author 1"
            rows[1].note.shouldBeNull()
            rows[2].note.shouldBeNull()
            rows[2].text.byline shouldBe "By Author 3"
        }

        @Test
        fun `a rated read row trails its rating to one decimal`() {
            // ----- Arrange -----
            val page = page(
                read = listOf(
                    pick(
                        id = 1,
                        rating = 4.0,
                    ),
                ),
            )

            // ----- Act -----
            val result = recommenderContentUiModel(
                page = page,
                expanded = emptySet(),
            )

            // ----- Assert -----
            val trailing = result.groups.single().cards.single().row().trailing
            trailing.shouldBeInstanceOf<BookCardTrailing.Rating>().label shouldBe "4.0"
        }

        @Test
        fun `an unrated read row trails a chevron`() {
            // ----- Arrange -----
            val page = page(
                read = listOf(
                    pick(
                        id = 1,
                        rating = null,
                    ),
                ),
            )

            // ----- Act -----
            val result = recommenderContentUiModel(
                page = page,
                expanded = emptySet(),
            )

            // ----- Assert -----
            result.groups.single().cards.single().row().trailing shouldBe BookCardTrailing.Chevron
        }

        @Test
        fun `rows outside the read group trail a chevron even when rated`() {
            // ----- Arrange -----
            val page = page(
                stillOnYourList = listOf(
                    pick(
                        id = 1,
                        rating = 5.0,
                    ),
                ),
                didNotFinish = listOf(
                    pick(
                        id = 2,
                        rating = 2.0,
                    ),
                ),
            )

            // ----- Act -----
            val result = recommenderContentUiModel(
                page = page,
                expanded = emptySet(),
            )

            // ----- Assert -----
            result.groups.map { it.cards.single().row().trailing } shouldBe
                listOf(BookCardTrailing.Chevron, BookCardTrailing.Chevron)
        }
    }

    @Nested
    inner class Groups {
        @Test
        fun `an empty group is omitted`() {
            // ----- Arrange -----
            val page = page(
                stillOnYourList = picks(1),
                didNotFinish = picks(1),
            )

            // ----- Act -----
            val result = recommenderContentUiModel(
                page = page,
                expanded = emptySet(),
            )

            // ----- Assert -----
            result.groups.map { it.group } shouldBe listOf(
                RecommenderGroup.STILL_ON_YOUR_LIST,
                RecommenderGroup.DID_NOT_FINISH,
            )
        }

        @Test
        fun `five rows stay whole with no toggle`() {
            // ----- Arrange -----
            val page = page(stillOnYourList = picks(5))

            // ----- Act -----
            val result = recommenderContentUiModel(
                page = page,
                expanded = emptySet(),
            )

            // ----- Assert -----
            val group = result.groups.single()
            group.cards shouldHaveSize 5
            group.toggle.shouldBeNull()
        }

        @Test
        fun `a collapsed group shows five rows with a Show more toggle`() {
            // ----- Arrange -----
            val page = page(stillOnYourList = picks(8))

            // ----- Act -----
            val result = recommenderContentUiModel(
                page = page,
                expanded = emptySet(),
            )

            // ----- Assert -----
            val group = result.groups.single()
            group.cards shouldHaveSize 5
            group.toggle.shouldNotBeNull().content.shouldBeInstanceOf<PillButtonContent.Label>().text shouldBe "Show more"
        }

        @Test
        fun `an expanded group shows every row with a Show less toggle`() {
            // ----- Arrange -----
            val page = page(stillOnYourList = picks(8))

            // ----- Act -----
            val result = recommenderContentUiModel(
                page = page,
                expanded = setOf(RecommenderGroup.STILL_ON_YOUR_LIST),
            )

            // ----- Assert -----
            val group = result.groups.single()
            group.cards shouldHaveSize 8
            group.toggle.shouldNotBeNull().content.shouldBeInstanceOf<PillButtonContent.Label>().text shouldBe "Show less"
        }

        @Test
        fun `expanding one group leaves the others collapsed`() {
            // ----- Arrange -----
            val page = page(
                stillOnYourList = picks(8),
                read = picks(8),
            )

            // ----- Act -----
            val result = recommenderContentUiModel(
                page = page,
                expanded = setOf(RecommenderGroup.READ),
            )

            // ----- Assert -----
            result.groups.map { it.cards.size } shouldBe listOf(5, 8)
        }
    }

    @Nested
    inner class BookSet {
        @Test
        fun `holds every pick across groups regardless of collapse`() {
            // ----- Arrange -----
            val page = page(
                stillOnYourList = picks(8),
                read = picks(2),
            )

            // ----- Act -----
            val result = recommenderBookSet(page)

            // ----- Assert -----
            result.cards shouldHaveSize 10
        }
    }
}
