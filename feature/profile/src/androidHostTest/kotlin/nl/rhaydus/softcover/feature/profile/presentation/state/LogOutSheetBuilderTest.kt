package nl.rhaydus.softcover.feature.profile.presentation.state

import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class LogOutSheetBuilderTest {
    @Nested
    inner class UnsyncedLine {
        @Test
        fun `is hidden when every write has synced`() {
            // ----- Arrange -----
            val unsyncedWriteCount = 0

            // ----- Act -----
            val sheet = logOutSheet(unsyncedWriteCount = unsyncedWriteCount)

            // ----- Assert -----
            sheet.unsyncedLine shouldBe null
        }

        @Test
        fun `stays visible when the count is unknown`() {
            // ----- Arrange -----
            val unsyncedWriteCount: Int? = null

            // ----- Act -----
            val sheet = logOutSheet(unsyncedWriteCount = unsyncedWriteCount)

            // ----- Assert -----
            sheet.unsyncedLine shouldNotBe null
        }

        @Test
        fun `speaks of one change in the singular`() {
            // ----- Arrange -----
            val unsyncedWriteCount = 1

            // ----- Act -----
            val sheet = logOutSheet(unsyncedWriteCount = unsyncedWriteCount)

            // ----- Assert -----
            sheet.unsyncedLine shouldBe "1 change hasn't reached Hardcover yet. Logging out now loses it."
        }

        @Test
        fun `speaks of several changes in the plural`() {
            // ----- Arrange -----
            val unsyncedWriteCount = 3

            // ----- Act -----
            val sheet = logOutSheet(unsyncedWriteCount = unsyncedWriteCount)

            // ----- Assert -----
            sheet.unsyncedLine shouldBe "3 changes haven't reached Hardcover yet. Logging out now loses them."
        }
    }
}
