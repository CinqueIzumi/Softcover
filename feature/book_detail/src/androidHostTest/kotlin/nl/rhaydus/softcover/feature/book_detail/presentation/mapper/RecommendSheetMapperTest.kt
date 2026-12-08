package nl.rhaydus.softcover.feature.book_detail.presentation.mapper

import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import nl.rhaydus.softcover.core.component.sheet.SheetFooterUiModel
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.feature.book_detail.presentation.state.RecommendAddedPerson
import nl.rhaydus.softcover.feature.book_detail.presentation.state.RecommendBody
import nl.rhaydus.softcover.feature.book_detail.presentation.state.RecommendBodyUiModel
import nl.rhaydus.softcover.feature.book_detail.presentation.state.RecommendDraft
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class RecommendSheetMapperTest {
    private val recommenders = listOf(
        Recommender(
            id = 1,
            name = "Sam",
            note = null,
        ),
        Recommender(
            id = 2,
            name = "Samantha",
            note = null,
        ),
        Recommender(
            id = 3,
            name = "Mum",
            note = null,
        ),
    )

    private fun pick(
        query: String = "",
        selectedKeys: Set<String> = emptySet(),
        notes: Map<String, String> = emptyMap(),
        addedPeople: List<RecommendAddedPerson> = emptyList(),
        counts: Map<Long, Int> = emptyMap(),
    ): RecommendBodyUiModel.Pick = RecommendDraft(
        selectedKeys = selectedKeys,
        notes = notes,
        addedPeople = addedPeople,
        body = RecommendBody.Pick(query = query),
    ).toRecommendSheet(
        bookTitle = "Piranesi",
        recommenders = recommenders,
        counts = counts,
    ).body.shouldBeInstanceOf<RecommendBodyUiModel.Pick>()

    @Nested
    inner class ToRecommendSheet {
        @Test
        fun `orders people by count then name`() {
            // ----- Arrange -----
            val counts = mapOf(3L to 4, 1L to 1, 2L to 1)

            // ----- Act -----
            val result = pick(counts = counts)

            // ----- Assert -----
            result.people.map { it.row.name } shouldBe listOf("Mum", "Sam", "Samantha")
        }

        @Test
        fun `lists added people before existing ones`() {
            // ----- Arrange -----
            val added = listOf(
                RecommendAddedPerson(
                    key = addedPersonKey(0),
                    name = "Zed",
                    relation = "",
                ),
            )

            // ----- Act -----
            val result = pick(addedPeople = added)

            // ----- Assert -----
            result.people.first().row.name shouldBe "Zed"
        }

        @Test
        fun `filters people by the query ignoring case and surrounding whitespace`() {
            // ----- Arrange -----
            val query = "  SAM "

            // ----- Act -----
            val result = pick(query = query)

            // ----- Assert -----
            result.people.map { it.row.name } shouldBe listOf("Sam", "Samantha")
        }

        @Test
        fun `marks a selected person as selected`() {
            // ----- Arrange -----
            val key = recommenderKey(3)

            // ----- Act -----
            val result = pick(selectedKeys = setOf(key))

            // ----- Assert -----
            result.people.single { it.row.name == "Mum" }.row.selected shouldBe true
        }

        @Test
        fun `leaves an unselected person unselected`() {
            // ----- Arrange -----
            val key = recommenderKey(3)

            // ----- Act -----
            val result = pick(selectedKeys = setOf(key))

            // ----- Assert -----
            result.people.single { it.row.name == "Sam" }.row.selected shouldBe false
        }

        @Test
        fun `carries the note of a person`() {
            // ----- Arrange -----
            val key = recommenderKey(3)

            // ----- Act -----
            val result = pick(
                selectedKeys = setOf(key),
                notes = mapOf(key to "Brilliant"),
            )

            // ----- Assert -----
            result.people.single { it.row.name == "Mum" }.note.text shouldBe "Brilliant"
        }

        @Test
        fun `offers to add the query when nobody matches it exactly`() {
            // ----- Arrange -----
            val query = " Sa "

            // ----- Act -----
            val result = pick(query = query)

            // ----- Assert -----
            result.addLabel shouldBe "Add “Sa”"
        }

        @Test
        fun `offers a generic add when a person matches the query exactly`() {
            // ----- Arrange -----
            val query = "sam"

            // ----- Act -----
            val result = pick(query = query)

            // ----- Assert -----
            result.addLabel shouldBe "Add someone new"
        }

        @Test
        fun `counts an added person as an exact match`() {
            // ----- Arrange -----
            val added = listOf(
                RecommendAddedPerson(
                    key = addedPersonKey(0),
                    name = "Jun",
                    relation = "",
                ),
            )

            // ----- Act -----
            val result = pick(
                query = "jun",
                addedPeople = added,
            )

            // ----- Assert -----
            result.addLabel shouldBe "Add someone new"
        }
    }

    @Nested
    inner class ToRecommendSheetAddPersonName {
        private fun adding(name: String) = RecommendDraft(
            selectedKeys = emptySet(),
            notes = emptyMap(),
            addedPeople = emptyList(),
            body = RecommendBody.AddPerson(
                name = name,
                relation = "",
                note = "",
                query = "",
            ),
        ).toRecommendSheet(
            bookTitle = "Piranesi",
            recommenders = recommenders,
            counts = emptyMap(),
        )

        @Test
        fun `flags a name that clashes with a recommender`() {
            // ----- Arrange -----
            val name = " sAM "

            // ----- Act -----
            val result = adding(name = name)

            // ----- Assert -----
            result.body.shouldBeInstanceOf<RecommendBodyUiModel.AddPerson>().form.name.field.error.shouldNotBeNull()
        }

        @Test
        fun `disables the primary button for a name that clashes with a recommender`() {
            // ----- Arrange -----
            val name = " sAM "

            // ----- Act -----
            val result = adding(name = name)

            // ----- Assert -----
            result.scaffold.footer.shouldBeInstanceOf<SheetFooterUiModel.Inline>().primary.enabled shouldBe false
        }

        @Test
        fun `shows no error and enables the primary button for a fresh name`() {
            // ----- Arrange -----
            val name = "Jun"

            // ----- Act -----
            val result = adding(name = name)

            // ----- Assert -----
            result.body.shouldBeInstanceOf<RecommendBodyUiModel.AddPerson>().form.name.field.error shouldBe null
            result.scaffold.footer.shouldBeInstanceOf<SheetFooterUiModel.Inline>().primary.enabled shouldBe true
        }
    }

    @Nested
    inner class StrayDismissal {
        @Test
        fun `lets a stray swipe close the sheet while only the search query was typed`() {
            // ----- Arrange -----
            val draft = RecommendDraft(
                selectedKeys = emptySet(),
                notes = emptyMap(),
                addedPeople = emptyList(),
                body = RecommendBody.Pick(query = ""),
            ).asOpened().copy(body = RecommendBody.Pick(query = "Sam"))

            // ----- Act -----
            val result = draft.toRecommendSheet(
                bookTitle = "Piranesi",
                recommenders = recommenders,
                counts = emptyMap(),
            ).scaffold.dismissible

            // ----- Assert -----
            result shouldBe true
        }

        @Test
        fun `refuses a stray swipe once the chosen people differ from how it opened`() {
            // ----- Arrange -----
            val draft = RecommendDraft(
                selectedKeys = emptySet(),
                notes = emptyMap(),
                addedPeople = emptyList(),
                body = RecommendBody.Pick(query = ""),
            ).asOpened().copy(selectedKeys = setOf("1"))

            // ----- Act -----
            val result = draft.toRecommendSheet(
                bookTitle = "Piranesi",
                recommenders = recommenders,
                counts = emptyMap(),
            ).scaffold.dismissible

            // ----- Assert -----
            result shouldBe false
        }
    }
}
