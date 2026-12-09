package nl.rhaydus.softcover.feature.library.presentation.util

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class LibraryStatsTest {
    @Nested
    inner class FormatBookCount {
        @Test
        fun `returns "1 title" for count of 1`() {
            // ----- Arrange -----

            // ----- Act -----
            val result = formatBookCount(count = 1)

            // ----- Assert -----
            result shouldBe "1 title"
        }

        @Test
        fun `returns "N titles" for count of 0`() {
            // ----- Arrange -----

            // ----- Act -----
            val result = formatBookCount(count = 0)

            // ----- Assert -----
            result shouldBe "0 titles"
        }
    }
}
