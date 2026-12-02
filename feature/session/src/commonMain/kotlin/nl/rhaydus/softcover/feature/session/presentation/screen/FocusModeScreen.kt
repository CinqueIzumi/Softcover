package nl.rhaydus.softcover.feature.session.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.koin.koinScreenModel
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import nl.rhaydus.designsystem.haptics.LocalHaptics
import nl.rhaydus.designsystem.util.ObserveAsEvents
import nl.rhaydus.softcover.core.component.haptics.FeedbackEvent
import nl.rhaydus.softcover.core.component.haptics.play
import nl.rhaydus.softcover.core.component.sheet.SheetScaffold
import nl.rhaydus.softcover.core.component.sheet.SheetScaffoldEvent
import nl.rhaydus.softcover.core.component.sheet.modelOrNull
import nl.rhaydus.softcover.core.presentation.session.ActiveSessionController
import nl.rhaydus.softcover.core.presentation.session.ActiveSessionUiModel
import nl.rhaydus.softcover.feature.session.presentation.action.FocusModeAction
import nl.rhaydus.softcover.feature.session.presentation.action.OnFinishCancelledAction
import nl.rhaydus.softcover.feature.session.presentation.action.OnFinishConfirmedAction
import nl.rhaydus.softcover.feature.session.presentation.action.OnFinishSheetDismissedAction
import nl.rhaydus.softcover.feature.session.presentation.event.FocusModeEvent
import nl.rhaydus.softcover.feature.session.presentation.screen.section.FocusReadingPanel
import nl.rhaydus.softcover.feature.session.presentation.screenmodel.FocusModeScreenModel
import nl.rhaydus.softcover.feature.session.presentation.state.FocusModeUiState
import org.koin.compose.koinInject

/**
 * Distraction-free full-screen reading surface for the active session. An editorial hero on the page
 * surface (§3.3): eyebrow → cover → title → the running timer as a `statHero` hero stat → progress →
 * a quick page-update field → pause/resume + stop. Reads the shared [ActiveSessionController] directly
 * and pops itself the moment no session is active. The mobile actual sizes the hero to one phone
 * screen (system-bar + keyboard insets, compact cover); the desktop actual centres a wider reading
 * panel with a larger cover. The shared hero is [FocusReadingPanel].
 */
object FocusModeScreen : Screen {
    override val key: String = "focus-mode"

    @Composable
    override fun Content() {
        val controller = koinInject<ActiveSessionController>()
        val navigator = LocalNavigator.currentOrThrow
        val active by controller.activeSession.collectAsStateWithLifecycle()
        val screenModel = koinScreenModel<FocusModeScreenModel>()
        val state by screenModel.state.collectAsStateWithLifecycle()
        val haptics = LocalHaptics.current

        ObserveAsEvents(flow = screenModel.events) { event ->
            if (event is FeedbackEvent) haptics.play(event.feedback)

            when (event) {
                is FocusModeEvent.PageCommittedEvent -> Unit
            }
        }

        var lastActive by remember { mutableStateOf<ActiveSessionUiModel?>(null) }

        active?.let { lastActive = it.ui }

        val isSessionEnded = active == null

        LaunchedEffect(isSessionEnded) {
            if (isSessionEnded && navigator.lastItem == this@FocusModeScreen) navigator.pop()
        }

        val current = lastActive ?: return

        FocusModeScreenLayout(
            active = current,
            onPauseResume = {
                if (current.isPaused) controller.resume() else controller.pause()
            },
            onStop = {
                controller.stop()

                navigator.pop()
            },
            state = state,
            runAction = screenModel::runAction,
            onClose = { navigator.pop() },
        )

        state.finishSheet.modelOrNull?.let { scaffold ->
            SheetScaffold(
                model = scaffold,
                onEvent = { event ->
                    when (event) {
                        SheetScaffoldEvent.PrimaryClicked -> screenModel.runAction(OnFinishConfirmedAction)

                        SheetScaffoldEvent.SecondaryClicked -> screenModel.runAction(OnFinishCancelledAction)

                        SheetScaffoldEvent.Dismissed -> screenModel.runAction(OnFinishSheetDismissedAction)

                        SheetScaffoldEvent.HeaderActionClicked -> Unit
                    }
                },
                content = {},
            )
        }
    }
}

// The mobile actual sizes the reading hero to one phone screen (system-bar + keyboard insets); the
// desktop actual centres a wider reading panel with a larger cover and a desktop scrollbar. Both
// render the shared [FocusReadingPanel]. No default arguments — they are not allowed on an expect
// declaration, so every argument is supplied explicitly at the single call site above.
@Composable
internal expect fun FocusModeScreenLayout(
    active: ActiveSessionUiModel,
    onPauseResume: () -> Unit,
    onStop: () -> Unit,
    state: FocusModeUiState,
    runAction: (FocusModeAction) -> Unit,
    onClose: () -> Unit,
)
