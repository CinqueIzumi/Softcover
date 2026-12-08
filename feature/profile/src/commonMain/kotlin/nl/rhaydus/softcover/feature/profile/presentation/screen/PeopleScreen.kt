package nl.rhaydus.softcover.feature.profile.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.koin.koinScreenModel
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import nl.rhaydus.designsystem.haptics.LocalHaptics
import nl.rhaydus.designsystem.util.ObserveAsEvents
import nl.rhaydus.softcover.core.component.haptics.play
import nl.rhaydus.softcover.feature.profile.presentation.action.PeopleAction
import nl.rhaydus.softcover.feature.profile.presentation.event.PeopleEvent
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.PeopleScreenModel
import nl.rhaydus.softcover.feature.profile.presentation.state.PeopleUiState

class PeopleScreen : Screen {
    @Composable
    override fun Content() {
        val screenModel = koinScreenModel<PeopleScreenModel>()

        val state by screenModel.state.collectAsStateWithLifecycle()

        val navigator = LocalNavigator.currentOrThrow

        val haptics = LocalHaptics.current

        ObserveAsEvents(flow = screenModel.events) {
            when (it) {
                is PeopleEvent.OpenRecommender -> navigator.push(item = RecommenderScreen(recommenderId = it.recommenderId))

                is PeopleEvent.PersonAdded -> haptics.play(it.feedback)
            }
        }

        PeopleScreenLayout(
            state = state,
            runAction = screenModel::runAction,
            onNavigateUp = navigator::pop,
        )
    }
}

@Composable
internal expect fun PeopleScreenLayout(
    state: PeopleUiState,
    runAction: (PeopleAction) -> Unit,
    onNavigateUp: () -> Unit,
)
