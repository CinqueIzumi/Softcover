package nl.rhaydus.softcover.feature.profile.presentation.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import nl.rhaydus.designsystem.layout.cappedContentWidth
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.designsystem.theme.StandardPreview
import nl.rhaydus.softcover.core.component.bookcard.BookCardEvent
import nl.rhaydus.softcover.core.component.topbar.TopBar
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal actual fun RecommenderScreenLayout(
    state: RecommenderUiState,
    runAction: (RecommenderAction) -> Unit,
    onNavigateUp: () -> Unit,
    onBookCardEvent: (BookCardEvent) -> Unit,
) {
    Scaffold(
        modifier = Modifier.testTag(RecommenderTestTags.RECOMMENDER_SCREEN),
        topBar = {
            TopBar(
                model = state.topBar,
                onEvent = { event ->
                    when (event) {
                        TopBarEvent.BackClicked -> onNavigateUp()
                    }
                },
                actions = { colors ->
                    state.content?.let { content ->
                        RecommenderEditAction(
                            description = content.editDescription,
                            onClick = { runAction(OnPersonSheetOpenAction()) },
                            colors = colors,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .cappedContentWidth()
                .padding(horizontal = Spacing.gutter),
        ) {
            Spacer(modifier = Modifier.height(Spacing.xs))

            state.content?.let { content ->
                RecommenderBody(
                    content = content,
                    runAction = runAction,
                    onBookCardEvent = onBookCardEvent,
                )
            }

            Spacer(modifier = Modifier.height(Spacing.xl))
        }
    }

    PersonSheet(
        session = state.personSheet,
        onEvent = { runAction(it.toRecommenderAction()) },
    )
}

@StandardPreview
@Composable
private fun RecommenderScreenLightPreview() {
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
private fun RecommenderScreenDarkPreview() {
    SoftcoverTheme(brightness = SchemeBrightness.DARK) {
        RecommenderScreenLayout(
            state = RecommenderPreviewState,
            runAction = {},
            onNavigateUp = {},
            onBookCardEvent = {},
        )
    }
}
