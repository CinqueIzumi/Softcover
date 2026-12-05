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
import nl.rhaydus.softcover.feature.profile.presentation.action.OnChapterClosedAction
import nl.rhaydus.softcover.feature.profile.presentation.action.StatsAtlasAction
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.AtlasPages
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.DayDetailSheet
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.StatsAtlasBody
import nl.rhaydus.softcover.feature.profile.presentation.state.StatsAtlasUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal actual fun StatsAtlasScreenLayout(
    state: StatsAtlasUiState,
    runAction: (StatsAtlasAction) -> Unit,
    onNavigateUp: () -> Unit,
    onRecordEvent: (BookCardEvent) -> Unit,
    onWaitingEvent: (BookCardEvent) -> Unit,
) {
    val overviewScrollState = rememberScrollState()

    val closeChapter = { runAction(OnChapterClosedAction()) }

    Scaffold(
        modifier = Modifier.testTag(ProfileTestTags.STATS_ATLAS_SCREEN),
        topBar = {
            TopBar(
                model = state.topBar,
                onEvent = { event ->
                    when (event) {
                        TopBarEvent.BackClicked -> if (state.openChapter != null) closeChapter() else onNavigateUp()
                    }
                },
            )
        },
    ) { innerPadding ->
        AtlasPages(
            openChapter = state.openChapter,
            onCloseChapter = closeChapter,
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
        ) { chapter ->
            val chapterScrollState = rememberScrollState()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(if (chapter == null) overviewScrollState else chapterScrollState)
                    .cappedContentWidth()
                    .padding(horizontal = Spacing.gutter),
            ) {
                Spacer(modifier = Modifier.height(Spacing.xs))

                StatsAtlasBody(
                    state = state,
                    chapter = chapter,
                    runAction = runAction,
                    onRecordEvent = onRecordEvent,
                    onWaitingEvent = onWaitingEvent,
                )

                Spacer(modifier = Modifier.height(Spacing.xl))
            }
        }
    }

    DayDetailSheet(
        session = state.dayDetailSheet,
        runAction = runAction,
    )
}

@StandardPreview
@Composable
private fun StatsAtlasScreenLightPreview() {
    SoftcoverTheme(brightness = SchemeBrightness.LIGHT) {
        StatsAtlasScreenLayout(
            state = StatsAtlasPreviewState,
            runAction = {},
            onNavigateUp = {},
            onRecordEvent = {},
            onWaitingEvent = {},
        )
    }
}

@StandardPreview
@Composable
private fun StatsAtlasScreenDarkPreview() {
    SoftcoverTheme(brightness = SchemeBrightness.DARK) {
        StatsAtlasScreenLayout(
            state = StatsAtlasPreviewState,
            runAction = {},
            onNavigateUp = {},
            onRecordEvent = {},
            onWaitingEvent = {},
        )
    }
}

@StandardPreview
@Composable
private fun StatsAtlasChapterPageLightPreview() {
    SoftcoverTheme(brightness = SchemeBrightness.LIGHT) {
        StatsAtlasScreenLayout(
            state = StatsAtlasChapterPreviewState,
            runAction = {},
            onNavigateUp = {},
            onRecordEvent = {},
            onWaitingEvent = {},
        )
    }
}
