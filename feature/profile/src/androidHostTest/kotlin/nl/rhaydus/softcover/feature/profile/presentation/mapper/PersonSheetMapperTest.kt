package nl.rhaydus.softcover.feature.profile.presentation.mapper

import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.feature.profile.presentation.state.PersonDraft
import nl.rhaydus.softcover.feature.profile.presentation.state.PersonSheetBodyUiModel
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

private const val OWN_ID = 9L

class PersonSheetMapperTest {
    private fun draft(
        name: String = "Sam",
        confirmingRemove: Boolean = false,
        saving: Boolean = false,
    ) = PersonDraft(
        savedName = "Sam",
        name = name,
        relation = "",
        confirmingRemove = confirmingRemove,
        saving = saving,
    )

    private fun person(
        id: Long,
        name: String,
    ) = Recommender(
        id = id,
        name = name,
        note = null,
    )

    private fun PersonDraft.sheet(
        recommended: Int,
        people: List<Recommender> = emptyList(),
        recommenderId: Long = OWN_ID,
    ) = toPersonSheet(
        recommended = recommended,
        people = people,
        recommenderId = recommenderId,
    )

    @Nested
    inner class EditSheet {
        @Test
        fun `save is enabled for a typed name`() {
            // ----- Arrange -----
            val draft = draft(name = "Samuel")

            // ----- Act -----
            val result = draft.sheet(recommended = 4)

            // ----- Assert -----
            result.scaffold.footer.shouldNotBeNull().primary.shouldNotBeNull().enabled shouldBe true
        }

        @Test
        fun `save is disabled when the name is only whitespace`() {
            // ----- Arrange -----
            val draft = draft(name = "   ")

            // ----- Act -----
            val result = draft.sheet(recommended = 4)

            // ----- Assert -----
            result.scaffold.footer.shouldNotBeNull().primary.shouldNotBeNull().enabled shouldBe false
        }

        @Test
        fun `the avatar initial follows the typed name`() {
            // ----- Arrange -----
            val draft = draft(name = " alex")

            // ----- Act -----
            val result = draft.sheet(recommended = 4)

            // ----- Assert -----
            result.body.shouldBeInstanceOf<PersonSheetBodyUiModel.Edit>().form.initial shouldBe "A"
        }

        @Test
        fun `the avatar initial is empty when the name is cleared`() {
            // ----- Arrange -----
            val draft = draft(name = "")

            // ----- Act -----
            val result = draft.sheet(recommended = 4)

            // ----- Assert -----
            result.body.shouldBeInstanceOf<PersonSheetBodyUiModel.Edit>().form.initial shouldBe ""
        }

        @Test
        fun `the person's own name in another case has no field error`() {
            // ----- Arrange -----
            val draft = draft(name = "SAM")

            val people = listOf(
                person(
                    id = OWN_ID,
                    name = "Sam",
                ),
            )

            // ----- Act -----
            val result = draft.sheet(
                recommended = 4,
                people = people,
            )

            // ----- Assert -----
            val form = result.body.shouldBeInstanceOf<PersonSheetBodyUiModel.Edit>().form

            form.name.field.error shouldBe null
        }

        @Test
        fun `the person's own name in another case keeps save enabled`() {
            // ----- Arrange -----
            val draft = draft(name = "SAM")

            val people = listOf(
                person(
                    id = OWN_ID,
                    name = "Sam",
                ),
            )

            // ----- Act -----
            val result = draft.sheet(
                recommended = 4,
                people = people,
            )

            // ----- Assert -----
            result.scaffold.footer.shouldNotBeNull().primary.shouldNotBeNull().enabled shouldBe true
        }
        @Test
        fun `another person's name gives a field error`() {
            // ----- Arrange -----
            val draft = draft(name = " sam ")

            val people = listOf(
                person(
                    id = OWN_ID,
                    name = "Pat",
                ),
                person(
                    id = 2L,
                    name = "Sam",
                ),
            )

            // ----- Act -----
            val result = draft.sheet(
                recommended = 4,
                people = people,
            )

            // ----- Assert -----
            val form = result.body.shouldBeInstanceOf<PersonSheetBodyUiModel.Edit>().form

            form.name.field.error.shouldNotBeNull()
        }

        @Test
        fun `another person's name disables save`() {
            // ----- Arrange -----
            val draft = draft(name = " sam ")

            val people = listOf(
                person(
                    id = OWN_ID,
                    name = "Pat",
                ),
                person(
                    id = 2L,
                    name = "Sam",
                ),
            )

            // ----- Act -----
            val result = draft.sheet(
                recommended = 4,
                people = people,
            )

            // ----- Assert -----
            result.scaffold.footer.shouldNotBeNull().primary.shouldNotBeNull().enabled shouldBe false
        }
        @Test
        fun `save shows running while saving`() {
            // ----- Arrange -----
            val draft = draft(
                name = "Samuel",
                saving = true,
            )

            // ----- Act -----
            val result = draft.sheet(recommended = 4)

            // ----- Assert -----
            result.scaffold.footer.shouldNotBeNull().primary.shouldNotBeNull().running shouldBe true
        }
    }

    @Nested
    inner class ConfirmSheet {
        @Test
        fun `the description counts the recommended books in the plural`() {
            // ----- Arrange -----
            val draft = draft(confirmingRemove = true)

            // ----- Act -----
            val result = draft.sheet(recommended = 4)

            // ----- Assert -----
            result.scaffold.header.shouldNotBeNull().section.description.shouldNotBeNull()
                .joinToString(separator = "") { it.text } shouldBe
                "Sam comes off the 4 books they recommended, notes and all. The books stay in your library."
        }

        @Test
        fun `the description uses the singular book at one`() {
            // ----- Arrange -----
            val draft = draft(confirmingRemove = true)

            // ----- Act -----
            val result = draft.sheet(recommended = 1)

            // ----- Assert -----
            result.scaffold.header.shouldNotBeNull().section.description.shouldNotBeNull()
                .joinToString(separator = "") { it.text } shouldBe
                "Sam comes off the 1 book they recommended, notes and all. The books stay in your library."
        }
    }

    @Nested
    inner class AddSheet {
        @Test
        fun `save is disabled while the name is blank`() {
            // ----- Arrange -----
            val draft = draft(name = "  ")

            // ----- Act -----
            val result = draft.toAddPersonSheet(people = emptyList())

            // ----- Assert -----
            result.scaffold.footer.shouldNotBeNull().primary.shouldNotBeNull().enabled shouldBe false
        }

        @Test
        fun `save is unnamed while the name is blank`() {
            // ----- Arrange -----
            val draft = draft(name = "  ")

            // ----- Act -----
            val result = draft.toAddPersonSheet(people = emptyList())

            // ----- Assert -----
            result.scaffold.footer.shouldNotBeNull().primary.shouldNotBeNull().label shouldBe "Add"
        }
        @Test
        fun `save is enabled once a name is typed`() {
            // ----- Arrange -----
            val draft = draft(name = "  Grace ")

            // ----- Act -----
            val result = draft.toAddPersonSheet(people = emptyList())

            // ----- Assert -----
            result.scaffold.footer.shouldNotBeNull().primary.shouldNotBeNull().enabled shouldBe true
        }

        @Test
        fun `save names the trimmed person once a name is typed`() {
            // ----- Arrange -----
            val draft = draft(name = "  Grace ")

            // ----- Act -----
            val result = draft.toAddPersonSheet(people = emptyList())

            // ----- Assert -----
            result.scaffold.footer.shouldNotBeNull().primary.shouldNotBeNull().label shouldBe "Add Grace"
        }
        @Test
        fun `a clashing name in another case with surrounding spaces gives a field error`() {
            // ----- Arrange -----
            val draft = draft(name = "  sAM ")

            val people = listOf(
                person(
                    id = 2L,
                    name = "Sam",
                ),
            )

            // ----- Act -----
            val result = draft.toAddPersonSheet(people = people)

            // ----- Assert -----
            val form = result.body.shouldBeInstanceOf<PersonSheetBodyUiModel.Add>().form

            form.name.field.error.shouldNotBeNull()
        }

        @Test
        fun `a clashing name in another case with surrounding spaces disables add`() {
            // ----- Arrange -----
            val draft = draft(name = "  sAM ")

            val people = listOf(
                person(
                    id = 2L,
                    name = "Sam",
                ),
            )

            // ----- Act -----
            val result = draft.toAddPersonSheet(people = people)

            // ----- Assert -----
            result.scaffold.footer.shouldNotBeNull().primary.shouldNotBeNull().enabled shouldBe false
        }
        @Test
        fun `add shows running while saving`() {
            // ----- Arrange -----
            val draft = draft(
                name = "Grace",
                saving = true,
            )

            // ----- Act -----
            val result = draft.toAddPersonSheet(people = emptyList())

            // ----- Assert -----
            result.scaffold.footer.shouldNotBeNull().primary.shouldNotBeNull().running shouldBe true
        }
    }

    @Nested
    inner class StrayDismissal {
        @Test
        fun `lets a stray swipe close the sheet while the person is as it opened`() {
            // ----- Arrange -----
            val draft = draft().asOpened()

            // ----- Act -----
            val result = draft.sheet(recommended = 4).scaffold.dismissible

            // ----- Assert -----
            result shouldBe true
        }

        @Test
        fun `refuses a stray swipe once the name differs from how it opened`() {
            // ----- Arrange -----
            val draft = draft().asOpened().copy(name = "Samuel")

            // ----- Act -----
            val result = draft.sheet(recommended = 4).scaffold.dismissible

            // ----- Assert -----
            result shouldBe false
        }

        @Test
        fun `refuses a stray swipe on the remove question even with nothing typed`() {
            // ----- Arrange -----
            val draft = draft().asOpened().copy(confirmingRemove = true)

            // ----- Act -----
            val result = draft.sheet(recommended = 4).scaffold.dismissible

            // ----- Assert -----
            result shouldBe false
        }

        @Test
        fun `refuses a stray swipe once a new person has a relation typed`() {
            // ----- Arrange -----
            val draft = draft(name = "").asOpened().copy(relation = "my sister")

            // ----- Act -----
            val result = draft.toAddPersonSheet(people = emptyList()).scaffold.dismissible

            // ----- Assert -----
            result shouldBe false
        }
    }
}
