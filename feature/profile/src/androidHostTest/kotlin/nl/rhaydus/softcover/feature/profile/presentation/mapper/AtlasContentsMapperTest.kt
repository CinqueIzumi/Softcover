package nl.rhaydus.softcover.feature.profile.presentation.mapper

import io.kotest.matchers.shouldBe
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasChapter
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasChapterLinkUiModel
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasChapterLinksUiModel
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasContentsMark
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class AtlasContentsMapperTest {
    @Nested
    inner class AtlasContentsRowsMapping {
        @Test
        fun `lists every chapter in reading order, loading`() {
            // ----- Arrange -----
            val chapters = AtlasChapter.entries

            // ----- Act -----
            val result = atlasContentsRows()

            // ----- Assert -----
            result.map { it.chapter to it.isLoading } shouldBe chapters.map { it to true }
        }
    }

    @Nested
    inner class WithFindingMapping {
        @Test
        fun `ends loading on the given chapter only`() {
            // ----- Arrange -----
            val rows = atlasContentsRows()

            // ----- Act -----
            val result = rows.withFinding(
                chapter = AtlasChapter.IN_YOUR_WORDS,
                finding = "1 review written",
                mark = AtlasContentsMark.Quote,
            )

            // ----- Assert -----
            result.filter { it.isLoading.not() }.map {
                Triple(
                    it.chapter,
                    it.finding,
                    it.mark,
                )
            } shouldBe listOf(
                Triple(
                    AtlasChapter.IN_YOUR_WORDS,
                    "1 review written",
                    AtlasContentsMark.Quote,
                ),
            )
        }
    }

    @Nested
    inner class AtlasChapterLinksMapping {
        @Test
        fun `links each chapter to its neighbours`() {
            // ----- Arrange -----
            val links = atlasChapterLinks()

            // ----- Act -----
            val result = links.getValue(AtlasChapter.YOUR_READING_LIST)

            // ----- Assert -----
            result shouldBe AtlasChapterLinksUiModel(
                previous = AtlasChapterLinkUiModel(
                    chapter = AtlasChapter.YOUR_RATINGS,
                    eyebrow = "Previous · 04",
                    title = AtlasChapter.YOUR_RATINGS.title,
                ),
                next = AtlasChapterLinkUiModel(
                    chapter = AtlasChapter.IN_YOUR_WORDS,
                    eyebrow = "Next · 06",
                    title = AtlasChapter.IN_YOUR_WORDS.title,
                ),
            )
        }

        @Test
        fun `leaves the first chapter without a previous and the last without a next`() {
            // ----- Arrange -----
            val links = atlasChapterLinks()

            // ----- Act -----
            val outerEnds = links.getValue(AtlasChapter.entries.first()).previous to
                links.getValue(AtlasChapter.entries.last()).next

            // ----- Assert -----
            outerEnds shouldBe (null to null)
        }
    }
}
