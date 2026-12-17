package nl.rhaydus.softcover.core.corpus.data.mapper

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateRecommenderEntity
import nl.rhaydus.softcover.core.domain.model.Recommender
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class RecommenderMappersTest {
    @Nested
    inner class CleanedName {
        @Test
        fun `surrounding whitespace is trimmed`() {
            // ----- Arrange -----
            val name = "  Ada Lovelace \n"

            // ----- Act -----
            val result = name.cleanedName()

            // ----- Assert -----
            result shouldBe "Ada Lovelace"
        }

        @Test
        fun `a whitespace-only name is rejected`() {
            // ----- Arrange -----
            val name = " \t\n "

            // ----- Act & Assert -----
            shouldThrow<IllegalArgumentException> { name.cleanedName() }
        }

        @Test
        fun `an empty name is rejected`() {
            // ----- Arrange -----
            val name = ""

            // ----- Act & Assert -----
            shouldThrow<IllegalArgumentException> { name.cleanedName() }
        }
    }

    @Nested
    inner class CleanedNote {
        @Test
        fun `surrounding whitespace is trimmed`() {
            // ----- Arrange -----
            val note: String? = "  loved the ending \n"

            // ----- Act -----
            val result = note.cleanedNote()

            // ----- Assert -----
            result shouldBe "loved the ending"
        }

        @Test
        fun `a blank note becomes null`() {
            // ----- Arrange -----
            val notes = listOf("", "   ", "\n\t")

            // ----- Act -----
            val result = notes.map { it.cleanedNote() }

            // ----- Assert -----
            result shouldBe listOf(null, null, null)
        }

        @Test
        fun `a null note stays null`() {
            // ----- Arrange -----
            val note: String? = null

            // ----- Act -----
            val result = note.cleanedNote()

            // ----- Assert -----
            result.shouldBeNull()
        }
    }

    @Nested
    inner class ToEntity {
        @Test
        fun `the name key is derived from the name`() {
            // ----- Arrange -----
            val recommender = Recommender(
                id = 4L,
                name = "  Émile ",
                note = null,
            )

            // ----- Act -----
            val result = recommender.toEntity(userId = 1)

            // ----- Assert -----
            result shouldBe PrivateRecommenderEntity(
                id = 4L,
                userId = 1,
                name = "Émile",
                nameKey = "émile",
                note = null,
            )
        }
    }
}
