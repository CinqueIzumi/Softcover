package nl.rhaydus.softcover.core.uibinding.progress

import kotlinx.datetime.LocalDateTime
import nl.rhaydus.common.currentLocalDateTime
import nl.rhaydus.common.toHoursMinutesSeconds
import nl.rhaydus.softcover.core.component.progress.ProgressSheetMedium
import nl.rhaydus.softcover.core.component.progress.ProgressSheetStage
import nl.rhaydus.softcover.core.component.progress.ProgressSheetTab
import nl.rhaydus.softcover.core.component.progress.ProgressSheetUiModel
import nl.rhaydus.softcover.core.component.progress.ProgressTimeUnit
import nl.rhaydus.softcover.core.component.progress.finishQuestionScaffold
import nl.rhaydus.softcover.core.component.progress.progressTimeField
import nl.rhaydus.softcover.core.component.progress.shownFor
import nl.rhaydus.softcover.core.domain.model.Book
import kotlin.math.roundToInt

/**
 * Maps a [Book] onto what the progress sheet renders.
 *
 * [selectedTab] is the reader's stored last-used unit, shown through [shownProgressSheetTab].
 * [timeDraft] and [numberDraft] are their uncommitted time entry and hero number, or `null` to seed
 * from the book's position; the number lands on whichever of Page and Percentage is showing. [readAt]
 * is the reader's backdate, or `null` for "just now", shown relative to [now].
 *
 * **Two resolution asymmetries are deliberate.** The page
 * total falls back to the book's default edition when the current one has no page count, but the
 * audio total does *not* — it reads the current edition only. And the medium is chosen from the
 * current edition alone, so a print edition shelved against a book whose default is an audiobook
 * still logs pages. Adding a fallback to either would silently change which tabs a book offers.
 */
fun Book.toProgressSheetUiModel(
    selectedTab: ProgressSheetTab,
    timeDraft: ProgressTimeDraft? = null,
    numberDraft: String? = null,
    readAt: LocalDateTime? = null,
    now: LocalDateTime = currentLocalDateTime(),
    asksBeforeFinish: Boolean = false,
    stage: ProgressSheetStage = ProgressSheetStage.ENTRY,
): ProgressSheetUiModel {
    val shownTab = shownProgressSheetTab(selectedTab = selectedTab)

    val medium = if (isTimedProgress) {
        val draft = ProgressTimeDraft.resolve(
            stored = timeDraft,
            currentSeconds = progressCurrentSeconds,
        )

        val totalSeconds = progressTotalSeconds

        val enteredMinutes = draft.minutes.toIntOrNull() ?: 0

        val enteredSeconds = (draft.hours.toIntOrNull() ?: 0) * 3600 +
            enteredMinutes * 60 +
            (draft.seconds.toIntOrNull() ?: 0)

        ProgressSheetMedium.Timed(
            totalSeconds = totalSeconds,
            hours = progressTimeField(
                unit = ProgressTimeUnit.HOURS,
                text = draft.hours,
            ),
            minutes = progressTimeField(
                unit = ProgressTimeUnit.MINUTES,
                text = draft.minutes,
            ),
            seconds = progressTimeField(
                unit = ProgressTimeUnit.SECONDS,
                text = draft.seconds,
            ),
            suffix = if (totalSeconds > 0) "of ${totalSeconds.toClockText()}" else null,
            fraction = if (totalSeconds > 0) enteredSeconds.toFloat() / totalSeconds else 0f,
            canDecreaseMinutes = enteredMinutes > 0,
            canIncreaseMinutes = enteredMinutes < ProgressTimeUnit.MINUTES.maximum,
        )
    } else {
        val totalPages = progressTotalPages

        ProgressSheetMedium.Paged(
            totalPages = totalPages,
            page = numberDraft.takeIf { shownTab == ProgressSheetTab.PAGE } ?: progressPageText,
            suffix = if (totalPages > 0) "of $totalPages pages" else null,
        )
    }

    return ProgressSheetUiModel(
        medium = medium,
        percentage = numberDraft.takeIf { shownTab == ProgressSheetTab.PERCENTAGE } ?: progressPercentText,
        tabs = ProgressSheetUiModel.tabsFor(
            medium = medium,
            selectedTab = shownTab,
        ),
        whenRead = readAt.toWhenReadUiModel(now = now),
        scaffold = when (stage) {
            ProgressSheetStage.ENTRY -> ProgressSheetUiModel.scaffoldFor(
                bookTitle = displayTitle,
                isPaused = isPaused,
                asksBeforeFinish = asksBeforeFinish,
            )

            ProgressSheetStage.CONFIRM_FINISH -> finishQuestionScaffold(
                bookTitle = displayTitle,
                isTimed = isTimedProgress,
            )
        },
        stage = stage,
    )
}

private fun Int.toClockText(): String {
    val hms = toHoursMinutesSeconds()

    val hours = hms.hours.toString().padStart(
        length = 2,
        padChar = '0',
    )

    val minutes = hms.minutes.toString().padStart(
        length = 2,
        padChar = '0',
    )

    val seconds = hms.seconds.toString().padStart(
        length = 2,
        padChar = '0',
    )

    return "$hours:$minutes:$seconds"
}

/** Where the book's listening position currently stands, the seed for a fresh [ProgressTimeDraft]. */
val Book.progressCurrentSeconds: Int
    get() = currentRead?.currentSeconds ?: 0

fun Book.shownProgressSheetTab(selectedTab: ProgressSheetTab): ProgressSheetTab = selectedTab.shownFor(
    primaryTab = if (isTimedProgress) ProgressSheetTab.TIME else ProgressSheetTab.PAGE,
    hasKnownTotal = (if (isTimedProgress) progressTotalSeconds else progressTotalPages) > 0,
)

val Book.progressPageText: String
    get() = (currentRead?.currentPage ?: 0).toString()

val Book.progressPercentText: String
    get() = (currentRead?.progress?.roundToInt() ?: 0).toString()

private val Book.isTimedProgress: Boolean
    get() = currentEdition?.isAudiobook == true

private val Book.progressTotalPages: Int
    get() = currentEdition?.pages ?: defaultEdition?.pages ?: 0

private val Book.progressTotalSeconds: Int
    get() = currentEdition?.audioSeconds ?: 0
