package nl.rhaydus.softcover.feature.profile.presentation.screen

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import nl.rhaydus.designsystem.layout.cappedContentWidth
import nl.rhaydus.designsystem.layout.rememberBottomBarPadding
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.designsystem.theme.StandardPreview
import nl.rhaydus.softcover.core.component.topbar.TopBar
import nl.rhaydus.softcover.core.component.topbar.TopBarEvent
import nl.rhaydus.softcover.core.designsystem.presentation.theme.SchemeBrightness
import nl.rhaydus.softcover.core.designsystem.presentation.theme.SoftcoverTheme
import nl.rhaydus.softcover.feature.profile.presentation.action.PeopleAction
import nl.rhaydus.softcover.feature.profile.presentation.mapper.toPeopleAction
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.PersonSheet
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.peopleList
import nl.rhaydus.softcover.feature.profile.presentation.state.PeopleUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal actual fun PeopleScreenLayout(
    state: PeopleUiState,
    runAction: (PeopleAction) -> Unit,
    onNavigateUp: () -> Unit,
) {
    Scaffold(
        modifier = Modifier.testTag(PeopleTestTags.PEOPLE_SCREEN),
        topBar = {
            TopBar(
                model = state.topBar,
                onEvent = { event ->
                    when (event) {
                        TopBarEvent.BackClicked -> onNavigateUp()
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .cappedContentWidth()
                .padding(horizontal = Spacing.gutter),
            contentPadding = PaddingValues(
                top = Spacing.xs,
                bottom = Spacing.xl + rememberBottomBarPadding(),
            ),
        ) {
            peopleList(
                content = state.content,
                runAction = runAction,
            )
        }
    }

    PersonSheet(
        session = state.addSheet,
        onEvent = { event -> event.toPeopleAction()?.let(runAction) },
    )
}

@StandardPreview
@Composable
private fun PeopleScreenLightPreview() {
    SoftcoverTheme(brightness = SchemeBrightness.LIGHT) {
        PeopleScreenLayout(
            state = PeoplePreviewState,
            runAction = {},
            onNavigateUp = {},
        )
    }
}

@StandardPreview
@Composable
private fun PeopleScreenDarkPreview() {
    SoftcoverTheme(brightness = SchemeBrightness.DARK) {
        PeopleScreenLayout(
            state = PeoplePreviewState,
            runAction = {},
            onNavigateUp = {},
        )
    }
}
