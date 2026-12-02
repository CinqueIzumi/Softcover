package nl.rhaydus.softcover.core.component.progress

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.designsystem.theme.StandardPreview
import nl.rhaydus.softcover.core.component.control.SegmentedControl
import nl.rhaydus.softcover.core.component.control.SegmentedControlEvent
import nl.rhaydus.softcover.core.component.sheet.AdaptiveModalSheet
import nl.rhaydus.softcover.core.component.sheet.SheetScaffoldContent
import nl.rhaydus.softcover.core.component.sheet.SheetScaffoldEvent
import nl.rhaydus.softcover.core.designsystem.presentation.theme.SoftcoverTheme

/**
 * The modal sheet for editing reading progress: a `pages | percentage | time` segmented switcher over
 * a hero numeric input, an editorial suffix line and a wavy progress bar, plus the "when did you read
 * this?" backdating row, with the scaffold's footer carrying "Update progress" and "Mark as read"
 * ([ProgressSheetEvent.MarkAsReadRequested]).
 * Percentage is offered only when [ProgressSheetMedium.hasKnownTotal] is true — without a total a
 * fraction can only ever resolve to 0, so the tab is hidden rather than shown broken.
 *
 * With no known total, the sheet drops to its primary unit alone — hiding the "of N …" suffix and the
 * progress bar — and accepts free numeric/time entry with no clamp to a total. Reach for this sheet
 * before inventing a new "edit a single number on a book" surface.
 *
 * Both footer buttons dismiss the sheet through its animated hide after emitting their event; the host
 * only records the result and closes its session on [ProgressSheetEvent.Dismissed]. A sheet whose
 * scaffold comes from [ProgressSheetUiModel.scaffoldFor] with `asksBeforeFinish` stays open instead, and
 * the host may turn it to [ProgressSheetStage.CONFIRM_FINISH].
 */
@Composable
fun UpdateProgressBottomSheet(
    model: ProgressSheetUiModel,
    onEvent: (ProgressSheetEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dismissStarted = remember { mutableStateOf(false) }
    val outsideDismissAllowed = model.scaffold.dismissible && model.scaffold.busy.not() && dismissStarted.value.not()
    val motionScheme = MaterialTheme.motionScheme

    AdaptiveModalSheet(
        onDismissRequest = { onEvent(ProgressSheetEvent.Dismissed) },
        dismissOnTapOutside = outsideDismissAllowed,
        dismissOnBackPress = outsideDismissAllowed,
    ) {
        // Keyed on the stage, so typing recomposes in place and only a stage change animates.
        AnimatedContent(
            targetState = model,
            modifier = modifier,
            transitionSpec = {
                val fadeIn = fadeIn(animationSpec = motionScheme.defaultEffectsSpec())
                val fadeOut = fadeOut(animationSpec = motionScheme.defaultEffectsSpec())

                val sizeTransform = SizeTransform(clip = false) { _, _ ->
                    motionScheme.defaultSpatialSpec()
                }

                fadeIn togetherWith fadeOut using sizeTransform
            },
            contentKey = { shown -> shown.stage },
            label = "ProgressSheetStage",
        ) { shown ->
            SheetScaffoldContent(
                model = shown.scaffold,
                onEvent = { event ->
                    shown.stage.eventFor(event)?.let(onEvent)
                },
                dismissStarted = dismissStarted,
            ) {
                ProgressBottomSheetContent(
                    model = shown,
                    onEvent = onEvent,
                )
            }
        }
    }
}

private fun ProgressSheetStage.eventFor(event: SheetScaffoldEvent): ProgressSheetEvent? = when (event) {
    SheetScaffoldEvent.PrimaryClicked -> when (this) {
        ProgressSheetStage.ENTRY -> ProgressSheetEvent.UpdateRequested
        ProgressSheetStage.CONFIRM_FINISH -> ProgressSheetEvent.FinishConfirmed
    }

    SheetScaffoldEvent.SecondaryClicked -> when (this) {
        ProgressSheetStage.ENTRY -> ProgressSheetEvent.MarkAsReadRequested
        ProgressSheetStage.CONFIRM_FINISH -> ProgressSheetEvent.FinishCancelled
    }

    SheetScaffoldEvent.Dismissed -> ProgressSheetEvent.Dismissed

    SheetScaffoldEvent.HeaderActionClicked -> null
}

/** The sheet's body without the modal container, so the gallery and previews can host it inline. */
@Composable
internal fun ProgressBottomSheetContent(
    model: ProgressSheetUiModel,
    onEvent: (ProgressSheetEvent) -> Unit,
) {
    if (model.stage == ProgressSheetStage.CONFIRM_FINISH) {
        return
    }

    val medium = model.medium

    val activeTab = model.tabs.selected

    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectTapGestures(onTap = { focusManager.clearFocus() })
            }
            .padding(bottom = Spacing.xxs),
    ) {
        SegmentedControl(
            model = model.tabs,
            onEvent = { event ->
                when (event) {
                    is SegmentedControlEvent.Selected -> onEvent(ProgressSheetEvent.TabSelected(tab = event.key))
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(Spacing.xl))

        WhenReadRow(
            model = model.whenRead,
            onEvent = { event ->
                when (event) {
                    is WhenReadEvent.Shifted -> onEvent(ProgressSheetEvent.WhenReadShifted(minutes = event.minutes))

                    WhenReadEvent.Reset -> onEvent(ProgressSheetEvent.WhenReadReset)
                }
            },
        )

        Spacer(modifier = Modifier.height(Spacing.xl))

        // Percentage is the one tab both media share; the other two are the medium's own, so the
        // `when` on the sealed medium carries the compiler's exhaustiveness check rather than an
        // `activeTab` branch that would need an unreachable else.
        if (activeTab == ProgressSheetTab.PERCENTAGE) {
            ProgressBottomSheetPercentageContent(
                percentage = model.percentage,
                onEvent = onEvent,
            )
        } else {
            when (medium) {
                is ProgressSheetMedium.Paged -> ProgressBottomSheetPageContent(
                    medium = medium,
                    onEvent = onEvent,
                )

                is ProgressSheetMedium.Timed -> ProgressBottomSheetTimeContent(
                    medium = medium,
                    onEvent = onEvent,
                )
            }
        }
    }
}

/**
 * The previews render `ProgressSheetUiModel.previews` rather than re-declaring their own values, so
 * the preview set and the `:showcase` app's fixture set are one list and cannot drift. The
 * fixtures are selected by what they demonstrate rather than by index, so reordering `previews`
 * cannot silently repoint a preview at a different case.
 */
@StandardPreview
@Composable
private fun ProgressSheetContentPagePreview() {
    ProgressSheetPreview(
        model = ProgressSheetUiModel.previews.getValue("Pages"),
    )
}

@StandardPreview
@Composable
private fun ProgressSheetContentPercentagePreview() {
    ProgressSheetPreview(
        model = ProgressSheetUiModel.previews.getValue("Percentage"),
    )
}

/** The audiobook layout — three time fields and an hh:mm:ss suffix — which had no preview before. */
@StandardPreview
@Composable
private fun ProgressSheetContentTimePreview() {
    ProgressSheetPreview(
        model = ProgressSheetUiModel.previews.getValue("Audiobook"),
    )
}

/** No page count known: the Percentage tab disappears and the suffix + indicator drop out. */
@StandardPreview
@Composable
private fun ProgressSheetContentNoTotalPreview() {
    ProgressSheetPreview(
        model = ProgressSheetUiModel.previews.getValue("Paged, no total"),
    )
}

@Composable
private fun ProgressSheetPreview(model: ProgressSheetUiModel) {
    SoftcoverTheme {
        SheetScaffoldContent(
            model = model.scaffold,
            onEvent = {},
        ) {
            ProgressBottomSheetContent(
                model = model,
                onEvent = {},
            )
        }
    }
}
