package nl.rhaydus.softcover.core.domain.model

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class RecommenderNameKeyTest {
    @Nested
    inner class Key {
        @Test
        fun `names differing only in accented letter case share a key`() {
            // ----- Arrange -----
            val upper = "Émile"
            val lower = "émile"

            // ----- Act -----
            val result = recommenderNameKey(upper)

            // ----- Assert -----
            result shouldBe recommenderNameKey(lower)
        }

        @Test
        fun `surrounding whitespace is ignored`() {
            // ----- Arrange -----
            val name = "  Sam \n"

            // ----- Act -----
            val result = recommenderNameKey(name)

            // ----- Assert -----
            result shouldBe "sam"
        }
    }
}
