package nl.rhaydus.softcover.core.uibinding.person

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class PersonInitialTest {
    @Nested
    inner class PersonInitialOf {
        @Test
        fun `upper-cases the first letter`() {
            // ----- Arrange -----
            val name = "sam"

            // ----- Act -----
            val result = personInitial(name = name)

            // ----- Assert -----
            result shouldBe "S"
        }

        @Test
        fun `skips leading whitespace and punctuation`() {
            // ----- Arrange -----
            val name = "  'sam"

            // ----- Act -----
            val result = personInitial(name = name)

            // ----- Assert -----
            result shouldBe "S"
        }

        @Test
        fun `counts a digit as the initial`() {
            // ----- Arrange -----
            val name = "3rd floor"

            // ----- Act -----
            val result = personInitial(name = name)

            // ----- Assert -----
            result shouldBe "3"
        }

        @Test
        fun `upper-cases a non-Latin letter`() {
            // ----- Arrange -----
            val name = "ömer"

            // ----- Act -----
            val result = personInitial(name = name)

            // ----- Assert -----
            result shouldBe "Ö"
        }

        @Test
        fun `keeps a letter from a script without case`() {
            // ----- Arrange -----
            val name = "ジュン"

            // ----- Act -----
            val result = personInitial(name = name)

            // ----- Assert -----
            result shouldBe "ジ"
        }

        @Test
        fun `gives empty for a blank name`() {
            // ----- Arrange -----
            val name = "   "

            // ----- Act -----
            val result = personInitial(name = name)

            // ----- Assert -----
            result shouldBe ""
        }

        @Test
        fun `gives empty for a punctuation-only name`() {
            // ----- Arrange -----
            val name = "-- ... !!"

            // ----- Act -----
            val result = personInitial(name = name)

            // ----- Assert -----
            result shouldBe ""
        }
    }
}
