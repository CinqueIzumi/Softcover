package nl.rhaydus.softcover.core.component.progress

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableList
import nl.rhaydus.softcover.core.component.chip.ChipLeading
import nl.rhaydus.softcover.core.component.chip.ChipUiModel
import nl.rhaydus.softcover.core.component.control.SegmentUiModel
import nl.rhaydus.softcover.core.component.control.SegmentedControlUiModel
import nl.rhaydus.softcover.core.component.gallery.UiModelPreviews
import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetFooterButton
import nl.rhaydus.softcover.core.component.sheet.SheetFooterEmphasis
import nl.rhaydus.softcover.core.component.sheet.SheetFooterUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetHeaderUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetModel
import nl.rhaydus.softcover.core.component.sheet.SheetScaffoldUiModel
import nl.rhaydus.softcover.core.designsystem.presentation.icon.SoftcoverIcon

/**
 * Everything `UpdateProgressBottomSheet` renders: the book it is logging against, what that book's
 * progress is measured in, and which entry tab is showing.
 *
 * [tabs] carries the entry tabs the medium offers and the one showing; build it with [tabsFor]. The
 * showing tab lives here rather than beside the model as a second parameter because it is part of
 * what the sheet draws, and the contract's § 7.1 signature admits only `model`, `onEvent` and
 * `modifier`. Its single *stored* home is the hosting feature's `UiState`; this field is derived from
 * it, so there is one writer and the two cannot drift.
 *
 * [percentage] is the Percentage tab's hero number: the reader's entry, or the book's whole percent
 * (0-100), already rounded.
 *
 * [whenRead] is the backdating row shared by every tab.
 */
@Immutable
data class ProgressSheetUiModel(
    val medium: ProgressSheetMedium,
    val percentage: String,
    val tabs: SegmentedControlUiModel<ProgressSheetTab>,
    val whenRead: WhenReadUiModel,
    val scaffold: SheetScaffoldUiModel,
    val stage: ProgressSheetStage = ProgressSheetStage.ENTRY,
) : SheetModel<ProgressSheetUiModel> {
    override val closeRequested: Boolean get() = scaffold.closeRequested

    override fun requestingClose(): ProgressSheetUiModel = copy(scaffold = scaffold.requestingClose())

    companion object : UiModelPreviews<ProgressSheetUiModel> {
        /**
         * Percentage entry needs a known total to convert a fraction into pages (or seconds); without one
         * it can only ever record 0, so it is offered only when that total is known. The primary unit —
         * time for an audiobook, pages otherwise — always stays, allowing free entry even with no total.
         * A [selectedTab] that is not offered (a stored PAGE on an audiobook) falls back to the primary one.
         */
        fun tabsFor(
            medium: ProgressSheetMedium,
            selectedTab: ProgressSheetTab,
        ): SegmentedControlUiModel<ProgressSheetTab> {
            val primaryTab = when (medium) {
                is ProgressSheetMedium.Timed -> ProgressSheetTab.TIME
                is ProgressSheetMedium.Paged -> ProgressSheetTab.PAGE
            }

            val offered = if (medium.hasKnownTotal) {
                listOf(primaryTab, ProgressSheetTab.PERCENTAGE)
            } else {
                listOf(primaryTab)
            }

            return SegmentedControlUiModel(
                options = offered
                    .map { tab ->
                        SegmentUiModel(
                            key = tab,
                            label = tab.tabName,
                        )
                    }
                    .toImmutableList(),
                selected = selectedTab.shownFor(
                    primaryTab = primaryTab,
                    hasKnownTotal = medium.hasKnownTotal,
                ),
            )
        }

        /**
         * With [asksBeforeFinish] neither button closes the sheet: "Mark as read" and an update that reaches the
         * end turn to the finish question, so the host closes the sheet itself after a plain update.
         */
        fun scaffoldFor(
            bookTitle: String,
            isPaused: Boolean = false,
            asksBeforeFinish: Boolean = false,
        ): SheetScaffoldUiModel = SheetScaffoldUiModel(
            header = SheetHeaderUiModel(
                section = SectionHeaderUiModel.Section(
                    eyebrow = if (isPaused) "On hold" else "Reading progress",
                    headline = bookTitle,
                ),
            ),
            footer = SheetFooterUiModel.Stacked(
                primary = SheetFooterButton(
                    label = if (isPaused) "Update and resume" else "Update progress",
                    dismissesSheet = asksBeforeFinish.not(),
                ),
                secondary = SheetFooterButton(
                    label = "Mark as read",
                    dismissesSheet = asksBeforeFinish.not(),
                    emphasis = SheetFooterEmphasis.Outlined,
                    icon = SoftcoverIcon.Check,
                ),
            ),
        )

        private fun fixture(
            bookTitle: String,
            medium: ProgressSheetMedium,
            percentage: String,
            selectedTab: ProgressSheetTab,
        ): ProgressSheetUiModel = ProgressSheetUiModel(
            medium = medium,
            percentage = percentage,
            tabs = tabsFor(
                medium = medium,
                selectedTab = selectedTab,
            ),
            whenRead = WhenReadUiModel(
                chip = ChipUiModel(
                    key = "when-read",
                    label = "Just now",
                    leading = ChipLeading.Icon(icon = SoftcoverIcon.DateRange),
                ),
                dayLabel = "Today",
                timeLabel = "09:41",
                canShiftLater = false,
            ),
            scaffold = scaffoldFor(bookTitle = bookTitle),
        )

        /**
         * One fixture per branch that changes the sheet's anatomy — not per string. The two
         * "no total" fixtures are the interesting ones: with no page count or runtime to divide by,
         * the sheet drops the Percentage tab entirely and hides the suffix line and the progress
         * indicator, so they exercise a different layout rather than different copy.
         */
        override val previews: ImmutableMap<String, ProgressSheetUiModel> = persistentMapOf(
            "Pages" to fixture(
                bookTitle = "The Dungeon Anarchist's Cookbook",
                medium = ProgressSheetMedium.Paged(
                    totalPages = 534,
                    page = "80",
                    suffix = "of 534 pages",
                ),
                percentage = "15",
                selectedTab = ProgressSheetTab.PAGE,
            ),
            "Percentage" to fixture(
                bookTitle = "The Dungeon Anarchist's Cookbook",
                medium = ProgressSheetMedium.Paged(
                    totalPages = 534,
                    page = "187",
                    suffix = "of 534 pages",
                ),
                percentage = "35",
                selectedTab = ProgressSheetTab.PERCENTAGE,
            ),
            "Paged, no total" to fixture(
                bookTitle = "Piranesi",
                medium = ProgressSheetMedium.Paged(
                    totalPages = 0,
                    page = "42",
                    suffix = null,
                ),
                percentage = "0",
                selectedTab = ProgressSheetTab.PAGE,
            ),
            "Audiobook" to fixture(
                bookTitle = "The Name of the Wind",
                medium = ProgressSheetMedium.Timed(
                    totalSeconds = 100_320,
                    hours = progressTimeField(
                        unit = ProgressTimeUnit.HOURS,
                        text = "3",
                    ),
                    minutes = progressTimeField(
                        unit = ProgressTimeUnit.MINUTES,
                        text = "20",
                    ),
                    seconds = progressTimeField(
                        unit = ProgressTimeUnit.SECONDS,
                        text = "45",
                    ),
                    suffix = "of 27:52:00",
                    fraction = 0.12f,
                    canDecreaseMinutes = true,
                    canIncreaseMinutes = true,
                ),
                percentage = "12",
                selectedTab = ProgressSheetTab.TIME,
            ),
            "Finish question" to fixture(
                bookTitle = "Piranesi",
                medium = ProgressSheetMedium.Paged(
                    totalPages = 272,
                    page = "272",
                    suffix = "of 272 pages",
                ),
                percentage = "100",
                selectedTab = ProgressSheetTab.PAGE,
            ).copy(
                scaffold = finishQuestionScaffold(
                    bookTitle = "Piranesi",
                    isTimed = false,
                ),
                stage = ProgressSheetStage.CONFIRM_FINISH,
            ),
            "Audiobook, no total" to fixture(
                bookTitle = "The Name of the Wind",
                medium = ProgressSheetMedium.Timed(
                    totalSeconds = 0,
                    hours = progressTimeField(
                        unit = ProgressTimeUnit.HOURS,
                        text = "1",
                    ),
                    minutes = progressTimeField(
                        unit = ProgressTimeUnit.MINUTES,
                        text = "0",
                    ),
                    seconds = progressTimeField(
                        unit = ProgressTimeUnit.SECONDS,
                        text = "0",
                    ),
                    suffix = null,
                    fraction = 0f,
                    canDecreaseMinutes = false,
                    canIncreaseMinutes = true,
                ),
                percentage = "0",
                selectedTab = ProgressSheetTab.TIME,
            ),
        )
    }
}
