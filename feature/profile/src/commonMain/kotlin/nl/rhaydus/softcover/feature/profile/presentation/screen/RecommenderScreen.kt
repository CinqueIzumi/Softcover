package nl.rhaydus.softcover.feature.profile.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.core.screen.ScreenKey
import cafe.adriel.voyager.core.screen.uniqueScreenKey
import cafe.adriel.voyager.koin.koinScreenModel
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import nl.rhaydus.designsystem.util.ObserveAsEvents
import nl.rhaydus.softcover.core.component.bookcard.BookCardEvent
import nl.rhaydus.softcover.feature.profile.presentation.action.RecommenderAction
import nl.rhaydus.softcover.feature.profile.presentation.event.RecommenderEvent
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.RecommenderScreenModel
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderUiState
import org.koin.core.parameter.parametersOf

class RecommenderScreen(val recommenderId: Long) : Screen {
    override val key: ScreenKey = "recommender-$recommenderId-$uniqueScreenKey"

    @Composable
    override fun Content() {
        val screenModel = koinScreenModel<RecommenderScreenModel> { parametersOf(recommenderId) }

        val state by screenModel.state.collectAsStateWithLifecycle()

        val navigator = LocalNavigator.currentOrThrow

        ObserveAsEvents(flow = screenModel.events) {
            when (it) {
                is RecommenderEvent.NavigateBack -> navigator.pop()
            }
        }

        RecommenderScreenLayout(
            state = state,
            runAction = screenModel::runAction,
            onNavigateUp = navigator::pop,
            onBookCardEvent = rememberSurfaceBookEventHandler(
                set = state.books,
                navigator = navigator,
            ) { it.book to it.surface },
        )
    }
}

@Composable
internal expect fun RecommenderScreenLayout(
    state: RecommenderUiState,
    runAction: (RecommenderAction) -> Unit,
    onNavigateUp: () -> Unit,
    onBookCardEvent: (BookCardEvent) -> Unit,
)
