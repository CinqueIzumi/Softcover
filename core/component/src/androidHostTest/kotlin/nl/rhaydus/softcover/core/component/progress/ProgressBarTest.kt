package nl.rhaydus.softcover.core.component.progress

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ProgressBarTest {
    @Nested
    inner class ShowsPaceSegment {
        @Test
        fun `no expected point shows no segment`() {
            // ----- Arrange -----
            val expectedFraction: Float? = null

            // ----- Act -----
            val result = showsPaceSegment(
                fraction = 0.3f,
                expectedFraction = expectedFraction,
            )

            // ----- Assert -----
            result shouldBe false
        }

        @Test
        fun `behind the expected point shows a segment`() {
            // ----- Arrange -----
            val expectedFraction = 0.2f

            // ----- Act -----
            val result = showsPaceSegment(
                fraction = 0.15f,
                expectedFraction = expectedFraction,
            )

            // ----- Assert -----
            result shouldBe true
        }

        @Test
        fun `ahead of the expected point shows a segment`() {
            // ----- Arrange -----
            val expectedFraction = 0.4f

            // ----- Act -----
            val result = showsPaceSegment(
                fraction = 0.6f,
                expectedFraction = expectedFraction,
            )

            // ----- Assert -----
            result shouldBe true
        }

        @Test
        fun `a difference under half a percent counts as even`() {
            // ----- Arrange -----
            val expectedFraction = 0.5f

            // ----- Act -----
            val behind = showsPaceSegment(
                fraction = 0.497f,
                expectedFraction = expectedFraction,
            )

            val ahead = showsPaceSegment(
                fraction = 0.503f,
                expectedFraction = expectedFraction,
            )

            // ----- Assert -----
            behind shouldBe false
            ahead shouldBe false
        }
    }
}
