package nl.rhaydus.softcover.core.component.bookcard

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.deadline.DeadlineSummaryUiModel

/** A `null` [Column.cover] still reserves the cover's 2:3 footprint. */
@Immutable
sealed interface BookCardVariant {
    data class CoverOnly(val cover: BookCardCover) : BookCardVariant

    /**
     * @property hasMenu Draws the overflow button over the cover's top-end corner; a tap emits
     * [BookCardEvent.MenuClicked].
     * @property bookmark Draws over the cover's top-start corner; a tap emits
     * [BookCardEvent.TrailingClicked].
     */
    data class Column(
        val cover: BookCardCover?,
        val text: BookCardContent,
        val hasMenu: Boolean = false,
        val bookmark: BookCardTrailing.Bookmark? = null,
    ) : BookCardVariant

    /**
     * [BookCardContent.eyebrow] of [text] draws above the cover. The tile draws no progress, selection, menu or
     * bookmark, so [BookCardDecorations.progress] and [BookCardDecorations.selection] are ignored.
     */
    data class Tile(
        val cover: BookCardCover,
        val text: BookCardContent,
    ) : BookCardVariant

    /**
     * @property lead `null` is a coverless row.
     * @property note Replaces the byline when present.
     * @property startSession Shows a "Start session" link under the progress bar that emits
     * [BookCardEvent.StartSessionClicked]; toggling it animates the row's height.
     */
    data class Row(
        val size: Size,
        val lead: BookCardLead?,
        val text: BookCardContent,
        val note: String? = null,
        val trailing: BookCardTrailing? = null,
        val deadline: DeadlineSummaryUiModel? = null,
        val contentHorizontalInset: Dp = 0.dp,
        val contentVerticalInset: Dp = Spacing.sm,
        val startSession: Boolean = false,
    ) : BookCardVariant {
        /** Sets the lead's width (40, 56 or 74dp) and the title's type and line count. */
        enum class Size {
            Compact,
            Standard,
            Large,
        }
    }
}
