package nl.rhaydus.softcover.feature.profile.presentation.mapper

import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import nl.rhaydus.softcover.core.component.callout.CalloutActionUiModel
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class LibraryUpdateCalloutMapperTest {
    @Nested
    inner class LibraryUpdateCallout {
        @Test
        fun `fills the progress by the share of books already fetched`() {
            // ----- Arrange -----

            // ----- Act -----
            val callout = libraryUpdateCallout(
                total = 4,
                remaining = 1,
            )

            // ----- Assert -----
            (callout.callToAction as CalloutActionUiModel.Progress).fraction shouldBe 0.75f
        }

        @Test
        fun `keeps the progress empty when more books are unfetched than at the start`() {
            // ----- Arrange -----

            // ----- Act -----
            val callout = libraryUpdateCallout(
                total = 4,
                remaining = 6,
            )

            // ----- Assert -----
            (callout.callToAction as CalloutActionUiModel.Progress).fraction shouldBe 0f
        }

        @Test
        fun `names a single book in the singular`() {
            // ----- Arrange -----

            // ----- Act -----
            val callout = libraryUpdateCallout(
                total = 1,
                remaining = 1,
            )

            // ----- Assert -----
            callout.body shouldContain "your 1 book is being fetched again"
        }

        @Test
        fun `names several books in the plural`() {
            // ----- Arrange -----

            // ----- Act -----
            val callout = libraryUpdateCallout(
                total = 12,
                remaining = 5,
            )

            // ----- Assert -----
            callout.body shouldContain "your 12 books are being fetched again"
        }
    }
}
