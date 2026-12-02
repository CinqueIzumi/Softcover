package nl.rhaydus.softcover.feature.profile.presentation.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import nl.rhaydus.designsystem.layout.cappedContentWidth
import nl.rhaydus.designsystem.layout.rememberBottomBarPadding
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.designsystem.theme.StandardPreview
import nl.rhaydus.softcover.core.component.topbar.EditorialTopBar
import nl.rhaydus.softcover.core.component.topbar.TopBarEvent
import nl.rhaydus.softcover.core.designsystem.presentation.theme.SchemeBrightness
import nl.rhaydus.softcover.core.designsystem.presentation.theme.SoftcoverTheme
import nl.rhaydus.softcover.feature.profile.presentation.action.PeopleAction
import nl.rhaydus.softcover.feature.profile.presentation.mapper.toPeopleAction
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.PersonSheet
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.peopleList
import nl.rhaydus.softcover.feature.profile.presentation.state.PeopleUiState

@Composable
internal actual fun PeopleScreenLayout(
    state: PeopleUiState,
    runAction: (PeopleAction) -> Unit,
    onNavigateUp: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag(PeopleTestTags.PEOPLE_SCREEN),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            EditorialTopBar(
                model = state.topBar,
                onEvent = { event ->
                    when (event) {
                        TopBarEvent.BackClicked -> onNavigateUp()
                    }
                },
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .cappedContentWidth()
                    .padding(horizontal = Spacing.gutter),
                contentPadding = PaddingValues(
                    top = Spacing.xl,
                    bottom = Spacing.xl + rememberBottomBarPadding(),
                ),
            ) {
                peopleList(
                    content = state.content,
                    runAction = runAction,
                )
            }
        }
    }

    PersonSheet(
        session = state.addSheet,
        onEvent = { event -> event.toPeopleAction()?.let(runAction) },
    )
}

@StandardPreview
@Composable
private fun PeopleScreenDesktopLightPreview() {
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
private fun PeopleScreenDesktopDarkPreview() {
    SoftcoverTheme(brightness = SchemeBrightness.DARK) {
        PeopleScreenLayout(
            state = PeoplePreviewState,
            runAction = {},
            onNavigateUp = {},
        )
    }
}
