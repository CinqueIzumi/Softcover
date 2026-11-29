package nl.rhaydus.softcover.showcase.live.person.mapper

import io.kotest.matchers.shouldBe
import nl.rhaydus.softcover.core.component.person.PersonFormEvent
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class PersonLiveMapperTest {
    @Nested
    inner class Applying {
        @Test
        fun `derives the avatar initial from the typed name`() {
            // ----- Arrange -----
            val form = personForm()

            // ----- Act -----
            val result = form.applying(event = PersonFormEvent.NameChanged(text = "  'sam"))

            // ----- Assert -----
            result.initial shouldBe "S"
            result.name.field.text shouldBe "  'sam"
        }

        @Test
        fun `clears the avatar initial when the name is emptied`() {
            // ----- Arrange -----
            val form = personForm().applying(event = PersonFormEvent.NameChanged(text = "Sam"))

            // ----- Act -----
            val result = form.applying(event = PersonFormEvent.NameChanged(text = ""))

            // ----- Assert -----
            result.initial shouldBe ""
        }

        @Test
        fun `leaves the avatar initial and name alone when the relation changes`() {
            // ----- Arrange -----
            val form = personForm().applying(event = PersonFormEvent.NameChanged(text = "Sam"))

            // ----- Act -----
            val result = form.applying(event = PersonFormEvent.RelationChanged(text = "Zed"))

            // ----- Assert -----
            result.relation.field.text shouldBe "Zed"
            result.initial shouldBe "S"
            result.name.field.text shouldBe "Sam"
        }

        @Test
        fun `leaves the avatar initial and relation alone when the note changes`() {
            // ----- Arrange -----
            val form = personForm().applying(event = PersonFormEvent.NameChanged(text = "Sam"))

            // ----- Act -----
            val result = form.applying(event = PersonFormEvent.NoteChanged(text = "Worth it"))

            // ----- Assert -----
            result.note?.field?.text shouldBe "Worth it"
            result.initial shouldBe "S"
            result.relation.field.text shouldBe ""
        }
    }
}
