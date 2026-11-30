package nl.rhaydus.softcover.core.progresssheet.presentation

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDateTime
import nl.rhaydus.softcover.core.component.progress.ProgressSheetStage
import nl.rhaydus.softcover.core.component.progress.ProgressSheetTab
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ProgressSheetStateTest {
    @Nested
    inner class Opened {
        @Test
        fun `requests the sheet and clears a stale backdate`() {
            // ----- Arrange -----
            val state = ProgressSheetState(
                readAt = LocalDateTime(
                    2020,
                    1,
                    2,
                    9,
                    15,
                ),
            )

            // ----- Act -----
            val opened = state.opened()

            // ----- Assert -----
            opened.requested shouldBe true
            opened.readAt.shouldBeNull()
        }

        @Test
        fun `keeps the selected tab`() {
            // ----- Arrange -----
            val state = ProgressSheetState(tab = ProgressSheetTab.TIME)

            // ----- Act -----
            val opened = state.opened()

            // ----- Assert -----
            opened.tab shouldBe ProgressSheetTab.TIME
        }

        @Test
        fun `drops a number draft left from an earlier opening`() {
            // ----- Arrange -----
            val state = ProgressSheetState(numberDraft = "150")

            // ----- Act -----
            val opened = state.opened()

            // ----- Assert -----
            opened.numberDraft.shouldBeNull()
        }

        @Test
        fun `starts on the entry, not on a question left from an earlier opening`() {
            // ----- Arrange -----
            val state = ProgressSheetState(stage = ProgressSheetStage.CONFIRM_FINISH)

            // ----- Act -----
            val opened = state.opened()

            // ----- Assert -----
            opened.stage shouldBe ProgressSheetStage.ENTRY
        }
    }

    @Nested
    inner class WithTab {
        @Test
        fun `a different tab drops the number draft`() {
            // ----- Arrange -----
            val state = ProgressSheetState(numberDraft = "150")

            // ----- Act -----
            val result = state.withTab(
                tab = ProgressSheetTab.PERCENTAGE,
                shownTab = ProgressSheetTab.PAGE,
            )

            // ----- Assert -----
            result.tab shouldBe ProgressSheetTab.PERCENTAGE
            result.numberDraft.shouldBeNull()
        }

        @Test
        fun `the same tab keeps the number draft`() {
            // ----- Arrange -----
            val state = ProgressSheetState(numberDraft = "150")

            // ----- Act -----
            val result = state.withTab(
                tab = ProgressSheetTab.PAGE,
                shownTab = ProgressSheetTab.PAGE,
            )

            // ----- Assert -----
            result.numberDraft shouldBe "150"
        }

        @Test
        fun `selecting the tab a fallback already shows keeps the number draft`() {
            // ----- Arrange -----
            val state = ProgressSheetState(
                tab = ProgressSheetTab.PERCENTAGE,
                numberDraft = "150",
            )

            // ----- Act -----
            val result = state.withTab(
                tab = ProgressSheetTab.PAGE,
                shownTab = ProgressSheetTab.PAGE,
            )

            // ----- Assert -----
            result.tab shouldBe ProgressSheetTab.PAGE
            result.numberDraft shouldBe "150"
        }

        @Test
        fun `leaving the tab a fallback shows drops the number draft`() {
            // ----- Arrange -----
            val state = ProgressSheetState(numberDraft = "150")

            // ----- Act -----
            val result = state.withTab(
                tab = ProgressSheetTab.PAGE,
                shownTab = ProgressSheetTab.TIME,
            )

            // ----- Assert -----
            result.numberDraft.shouldBeNull()
        }
    }
}
