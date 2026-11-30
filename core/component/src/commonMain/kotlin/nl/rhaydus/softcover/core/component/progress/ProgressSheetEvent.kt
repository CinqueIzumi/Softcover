package nl.rhaydus.softcover.core.component.progress

/**
 * Everything the reader can do in `UpdateProgressBottomSheet`, as one sealed type behind a single
 * `onEvent` lambda (R1) rather than six hoisted callbacks.
 */
sealed interface ProgressSheetEvent {
    /** The reader switched entry unit. The host persists it as the book's last-used unit. */
    data class TabSelected(val tab: ProgressSheetTab) : ProgressSheetEvent

    data class NumberChanged(val text: String) : ProgressSheetEvent

    data object UpdateRequested : ProgressSheetEvent

    /** The reader edited one unit of the time entry; the host clamps it into the draft. */
    data class TimeChanged(
        val unit: ProgressTimeUnit,
        val text: String,
    ) : ProgressSheetEvent

    /** The reader pressed a minutes stepper; [delta] is -1 or +1. */
    data class MinutesStepped(val delta: Int) : ProgressSheetEvent

    /**
     * The sheet's own "Mark as read" action — the same transition the Shelve control's "Read" row
     * fires. When the sheet asks before finishing, it stays open and the host turns it to the finish
     * question; otherwise the sheet dismisses itself and the host only records the finish.
     */
    data object MarkAsReadRequested : ProgressSheetEvent

    data object FinishConfirmed : ProgressSheetEvent

    data object FinishCancelled : ProgressSheetEvent

    /**
     * The reader moved the backdate by [minutes] (negative is earlier). From "Just now" it starts at the
     * current moment; the host clamps the result so it is never in the future.
     */
    data class WhenReadShifted(val minutes: Int) : ProgressSheetEvent

    /** The reader dismissed the backdate; the host clears it back to "Just now". */
    data object WhenReadReset : ProgressSheetEvent

    data object Dismissed : ProgressSheetEvent
}
