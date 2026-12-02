package nl.rhaydus.softcover.feature.profile.presentation.screen

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import nl.rhaydus.designsystem.theme.StandardPreview
import nl.rhaydus.softcover.core.component.bookcard.BookCardEvent
import nl.rhaydus.softcover.core.component.layout.DesktopScrollPage
import nl.rhaydus.softcover.core.component.topbar.EditorialTopBar
import nl.rhaydus.softcover.core.component.topbar.TopBarEvent
import nl.rhaydus.softcover.core.designsystem.presentation.theme.SchemeBrightness
import nl.rhaydus.softcover.core.designsystem.presentation.theme.SoftcoverTheme
import nl.rhaydus.softcover.feature.profile.presentation.action.OnPersonSheetOpenAction
import nl.rhaydus.softcover.feature.profile.presentation.action.RecommenderAction
import nl.rhaydus.softcover.feature.profile.presentation.mapper.toRecommenderAction
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.PersonSheet
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.RecommenderBody
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.RecommenderEditAction
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderUiState

@Composable
internal actual fun RecommenderScreenLayout(
    state: RecommenderUiState,
    runAction: (RecommenderAction) -> Unit,
    onNavigateUp: () -> Unit,
    onBookCardEvent: (BookCardEvent) -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag(RecommenderTestTags.RECOMMENDER_SCREEN),
        color = MaterialTheme.colorScheme.background,
    ) {
        DesktopScrollPage(
            topBar = {
                EditorialTopBar(
                    model = state.topBar,
                    onEvent = { event ->
                        when (event) {
                            TopBarEvent.BackClicked -> onNavigateUp()
                        }
                    },
                    actions = {
                        state.content?.let { content ->
                            RecommenderEditAction(
                                description = content.editDescription,
                                onClick = { runAction(OnPersonSheetOpenAction()) },
                            )
                        }
                    },
                )
            },
        ) {
            state.content?.let { content ->
                RecommenderBody(
                    content = content,
                    runAction = runAction,
                    onBookCardEvent = onBookCardEvent,
                )
            }
        }
    }

    PersonSheet(
        session = state.personSheet,
        onEvent = { runAction(it.toRecommenderAction()) },
    )
}

@StandardPreview
@Composable
private fun RecommenderScreenDesktopLightPreview() {
    SoftcoverTheme(brightness = SchemeBrightness.LIGHT) {
        RecommenderScreenLayout(
            state = RecommenderPreviewState,
            runAction = {},
            onNavigateUp = {},
            onBookCardEvent = {},
        )
    }
}

@StandardPreview
@Composable
private fun RecommenderScreenDesktopDarkPreview() {
    SoftcoverTheme(brightness = SchemeBrightness.DARK) {
        RecommenderScreenLayout(
            state = RecommenderPreviewState,
            runAction = {},
            onNavigateUp = {},
            onBookCardEvent = {},
        )
    }
}
