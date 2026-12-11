package nl.rhaydus.softcover.core.uibinding.vibe

import io.kotest.matchers.shouldBe
import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.domain.model.SystemVibe
import nl.rhaydus.softcover.core.domain.model.SystemVibeDetails
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class SystemVibeHeaderMapperTest {
    private val details = SystemVibeDetails(
        title = "Top Picks",
        description = "The most popular books we think you'll love.",
    )

    @Nested
    inner class ToSectionHeader {
        @Test
        fun `uses the vibe's title as eyebrow and its description as headline`() {
            // ----- Arrange -----
            val ready = details

            // ----- Act -----
            val header = ready.toSectionHeader(
                vibe = SystemVibe.TopPicks,
                isPreparing = false,
            )

            // ----- Assert -----
            header shouldBe SectionHeaderUiModel.Section(
                eyebrow = "Top Picks",
                headline = "The most popular books we think you'll love.",
            )
        }

        @Test
        fun `shows only the title when the vibe has no description`() {
            // ----- Arrange -----
            val withoutDescription = details.copy(description = null)

            // ----- Act -----
            val header = withoutDescription.toSectionHeader(
                vibe = SystemVibe.TopPicks,
                isPreparing = false,
            )

            // ----- Assert -----
            header shouldBe SectionHeaderUiModel.Section(eyebrow = "Top Picks")
        }

        @Test
        fun `adds the preparing line under the headline while the vibe is being generated`() {
            // ----- Arrange -----
            val generating = details

            // ----- Act -----
            val header = generating.toSectionHeader(
                vibe = SystemVibe.TopPicks,
                isPreparing = true,
            ) as SectionHeaderUiModel.Section

            // ----- Assert -----
            header.description?.joinToString(separator = "") { it.text } shouldBe
                "Hardcover is still preparing your recommendations. Check back later."
        }

        @Test
        fun `is loading until the vibe's details are known`() {
            // ----- Arrange -----
            val unknown: SystemVibeDetails? = null

            // ----- Act -----
            val header = unknown.toSectionHeader(
                vibe = SystemVibe.TopPicks,
                isPreparing = false,
            )

            // ----- Assert -----
            header.isLoading shouldBe true
        }

        @Test
        fun `stands in with the wording of the rail's own vibe until its details are known`() {
            // ----- Arrange -----
            val unknown: SystemVibeDetails? = null

            // ----- Act -----
            val topPicks = unknown.toSectionHeader(
                vibe = SystemVibe.TopPicks,
                isPreparing = false,
            ) as SectionHeaderUiModel.Section

            val recommendations = unknown.toSectionHeader(
                vibe = SystemVibe.Recommendations,
                isPreparing = false,
            ) as SectionHeaderUiModel.Section

            // ----- Assert -----
            topPicks.eyebrow shouldBe "Top Picks"
            recommendations.eyebrow shouldBe "Recommendations"
        }
    }
}
