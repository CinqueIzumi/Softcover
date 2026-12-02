package nl.rhaydus.softcover.feature.book_detail.presentation.mapper

import io.kotest.matchers.shouldBe
import nl.rhaydus.softcover.core.domain.model.BookRecommendation
import nl.rhaydus.softcover.core.domain.model.NewRecommender
import nl.rhaydus.softcover.core.domain.model.PickedPerson
import nl.rhaydus.softcover.core.domain.model.RecommendationPick
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.feature.book_detail.presentation.state.RecommendAddedPerson
import nl.rhaydus.softcover.feature.book_detail.presentation.state.RecommendBody
import nl.rhaydus.softcover.feature.book_detail.presentation.state.RecommendDraft
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class RecommendDraftMapperTest {
    private fun draft(
        selectedKeys: Set<String> = emptySet(),
        notes: Map<String, String> = emptyMap(),
        addedPeople: List<RecommendAddedPerson> = emptyList(),
        body: RecommendBody = RecommendBody.Pick(query = ""),
    ) = RecommendDraft(
        selectedKeys = selectedKeys,
        notes = notes,
        addedPeople = addedPeople,
        body = body,
    )

    @Nested
    inner class ToRecommendDraft {
        @Test
        fun `selects the recommenders and seeds their notes`() {
            // ----- Arrange -----
            val recommendations = listOf(
                BookRecommendation(
                    bookId = 1,
                    recommenderId = 10,
                    note = "Loved it",
                ),
                BookRecommendation(
                    bookId = 1,
                    recommenderId = 11,
                    note = null,
                ),
            )

            // ----- Act -----
            val result = recommendations.toRecommendDraft()

            // ----- Assert -----
            result shouldBe draft(
                selectedKeys = setOf(recommenderKey(10), recommenderKey(11)),
                notes = mapOf(recommenderKey(10) to "Loved it"),
            )
        }
    }

    @Nested
    inner class WithPersonToggled {
        @Test
        fun `selects an unselected person`() {
            // ----- Arrange -----
            val start = draft()

            // ----- Act -----
            val result = start.withPersonToggled(recommenderKey(1))

            // ----- Assert -----
            result.selectedKeys shouldBe setOf(recommenderKey(1))
        }

        @Test
        fun `deselects a selected person`() {
            // ----- Arrange -----
            val start = draft(selectedKeys = setOf(recommenderKey(1), recommenderKey(2)))

            // ----- Act -----
            val result = start.withPersonToggled(recommenderKey(1))

            // ----- Assert -----
            result.selectedKeys shouldBe setOf(recommenderKey(2))
        }
    }

    @Nested
    inner class WithAddPersonStarted {
        @Test
        fun `prefills the name with the trimmed query and keeps the query`() {
            // ----- Arrange -----
            val start = draft(body = RecommendBody.Pick(query = "  Jun "))

            // ----- Act -----
            val result = start.withAddPersonStarted()

            // ----- Assert -----
            result.body shouldBe RecommendBody.AddPerson(
                name = "Jun",
                relation = "",
                note = "",
                query = "  Jun ",
            )
        }

        @Test
        fun `changes nothing while already adding a person`() {
            // ----- Arrange -----
            val start = draft(
                body = RecommendBody.AddPerson(
                    name = "Jun",
                    relation = "",
                    note = "",
                    query = "j",
                ),
            )

            // ----- Act -----
            val result = start.withAddPersonStarted()

            // ----- Assert -----
            result shouldBe start
        }
    }

    @Nested
    inner class WithAddPersonBack {
        @Test
        fun `restores the pick body with the query from before adding`() {
            // ----- Arrange -----
            val start = draft(
                body = RecommendBody.AddPerson(
                    name = "Jun",
                    relation = "friend",
                    note = "hi",
                    query = "ju",
                ),
            )

            // ----- Act -----
            val result = start.withAddPersonBack()

            // ----- Assert -----
            result.body shouldBe RecommendBody.Pick(query = "ju")
        }
    }

    @Nested
    inner class WithAddPersonConfirmed {
        private fun adding(name: String) = draft(
            selectedKeys = setOf(recommenderKey(1)),
            body = RecommendBody.AddPerson(
                name = name,
                relation = "A friend",
                note = "Read it twice",
                query = "ju",
            ),
        )

        @Test
        fun `adds the person selects them and returns to an empty pick`() {
            // ----- Arrange -----
            val start = adding(name = "  Jun ")

            // ----- Act -----
            val result = start.withAddPersonConfirmed(recommenders = emptyList())

            // ----- Assert -----
            result shouldBe draft(
                selectedKeys = setOf(recommenderKey(1), addedPersonKey(0)),
                notes = mapOf(addedPersonKey(0) to "Read it twice"),
                addedPeople = listOf(
                    RecommendAddedPerson(
                        key = addedPersonKey(0),
                        name = "Jun",
                        relation = "A friend",
                    ),
                ),
            )
        }

        @Test
        fun `keys each added person by how many were added before`() {
            // ----- Arrange -----
            val first = adding(name = "Jun").withAddPersonConfirmed(recommenders = emptyList())

            val second = first.copy(
                body = RecommendBody.AddPerson(
                    name = "Kit",
                    relation = "",
                    note = "",
                    query = "",
                ),
            )

            // ----- Act -----
            val result = second.withAddPersonConfirmed(recommenders = emptyList())

            // ----- Assert -----
            result.addedPeople.map { it.key } shouldBe listOf(addedPersonKey(0), addedPersonKey(1))
        }

        @Test
        fun `ignores a blank name`() {
            // ----- Arrange -----
            val start = adding(name = "   ")

            // ----- Act -----
            val result = start.withAddPersonConfirmed(recommenders = emptyList())

            // ----- Assert -----
            result shouldBe start
        }

        @Test
        fun `does not add a name clashing with a recommender and stays on the add form`() {
            // ----- Arrange -----
            val start = adding(name = "  sAM ")

            val recommenders = listOf(
                Recommender(
                    id = 1,
                    name = "Sam",
                    note = null,
                ),
            )

            // ----- Act -----
            val result = start.withAddPersonConfirmed(recommenders = recommenders)

            // ----- Assert -----
            result shouldBe start
        }

        @Test
        fun `does not add a name clashing with an earlier added person`() {
            // ----- Arrange -----
            val first = adding(name = "Jun").withAddPersonConfirmed(recommenders = emptyList())

            val second = first.copy(
                body = RecommendBody.AddPerson(
                    name = " jun",
                    relation = "",
                    note = "",
                    query = "",
                ),
            )

            // ----- Act -----
            val result = second.withAddPersonConfirmed(recommenders = emptyList())

            // ----- Assert -----
            result shouldBe second
        }
    }

    @Nested
    inner class ToRecommendationsSave {
        private val sam = Recommender(
            id = 1,
            name = "Sam",
            note = null,
        )
        private val mum = Recommender(
            id = 2,
            name = "Mum",
            note = null,
        )

        @Test
        fun `lists added people first then existing ones in the given order`() {
            // ----- Arrange -----
            val start = draft(
                selectedKeys = setOf(recommenderKey(1), recommenderKey(2), addedPersonKey(0)),
                addedPeople = listOf(
                    RecommendAddedPerson(
                        key = addedPersonKey(0),
                        name = "Jun",
                        relation = "",
                    ),
                ),
            )

            // ----- Act -----
            val result = start.toRecommendationsSave(orderedRecommenders = listOf(mum, sam))

            // ----- Assert -----
            result.picks.map { it.person } shouldBe listOf(
                PickedPerson.New(
                    person = NewRecommender(
                        name = "Jun",
                        note = null,
                    ),
                ),
                PickedPerson.Existing(id = 2),
                PickedPerson.Existing(id = 1),
            )
        }

        @Test
        fun `turns a blank note into null`() {
            // ----- Arrange -----
            val start = draft(
                selectedKeys = setOf(recommenderKey(1)),
                notes = mapOf(recommenderKey(1) to "   "),
            )

            // ----- Act -----
            val result = start.toRecommendationsSave(orderedRecommenders = listOf(sam))

            // ----- Assert -----
            result.picks.single().note shouldBe null
        }

        @Test
        fun `trims a note`() {
            // ----- Arrange -----
            val start = draft(
                selectedKeys = setOf(recommenderKey(2)),
                notes = mapOf(recommenderKey(2) to "  Brilliant "),
            )

            // ----- Act -----
            val result = start.toRecommendationsSave(orderedRecommenders = listOf(mum))

            // ----- Assert -----
            result.picks.single().note shouldBe "Brilliant"
        }

        @Test
        fun `turns a blank relation into no note on a new person`() {
            // ----- Arrange -----
            val start = draft(
                selectedKeys = setOf(addedPersonKey(0)),
                addedPeople = listOf(
                    RecommendAddedPerson(
                        key = addedPersonKey(0),
                        name = "Jun",
                        relation = "  ",
                    ),
                ),
            )

            // ----- Act -----
            val result = start.toRecommendationsSave(orderedRecommenders = emptyList())

            // ----- Assert -----
            result.picks.single().person shouldBe PickedPerson.New(
                person = NewRecommender(
                    name = "Jun",
                    note = null,
                ),
            )
        }

        @Test
        fun `keeps a deselected added person unpicked with their relation`() {
            // ----- Arrange -----
            val start = draft(
                selectedKeys = setOf(recommenderKey(1)),
                addedPeople = listOf(
                    RecommendAddedPerson(
                        key = addedPersonKey(0),
                        name = "Jun",
                        relation = "Colleague",
                    ),
                ),
            )

            // ----- Act -----
            val result = start.toRecommendationsSave(orderedRecommenders = listOf(sam))

            // ----- Assert -----
            result.unpickedPeople shouldBe listOf(
                NewRecommender(
                    name = "Jun",
                    note = "Colleague",
                ),
            )
        }

        @Test
        fun `does not pick a deselected added person or carry their note`() {
            // ----- Arrange -----
            val start = draft(
                selectedKeys = setOf(recommenderKey(1)),
                notes = mapOf(addedPersonKey(0) to "Gift"),
                addedPeople = listOf(
                    RecommendAddedPerson(
                        key = addedPersonKey(0),
                        name = "Jun",
                        relation = "Colleague",
                    ),
                ),
            )

            // ----- Act -----
            val result = start.toRecommendationsSave(orderedRecommenders = listOf(sam))

            // ----- Assert -----
            result.picks shouldBe listOf(
                RecommendationPick(
                    person = PickedPerson.Existing(id = 1),
                    note = null,
                ),
            )
        }
    }
}
