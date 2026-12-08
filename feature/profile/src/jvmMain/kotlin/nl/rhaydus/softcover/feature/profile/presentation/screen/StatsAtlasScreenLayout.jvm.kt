package nl.rhaydus.softcover.feature.profile.presentation.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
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
import nl.rhaydus.softcover.feature.profile.presentation.action.OnChapterClosedAction
import nl.rhaydus.softcover.feature.profile.presentation.action.StatsAtlasAction
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.AtlasPages
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.DayDetailSheet
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.StatsAtlasBody
import nl.rhaydus.softcover.feature.profile.presentation.state.StatsAtlasUiState

/**
 * Desktop Stats Atlas: an overview page and chapter pages that slide sideways. The opaque [Surface] keeps the screen beneath
 * the pushed Atlas from bleeding through during the navigation transition.
 */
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

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag(ProfileTestTags.STATS_ATLAS_SCREEN),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            EditorialTopBar(
                model = state.topBar,
                onEvent = { event ->
                    when (event) {
                        TopBarEvent.BackClicked -> if (state.openChapter != null) closeChapter() else onNavigateUp()
                    }
                },
            )

            AtlasPages(
                openChapter = state.openChapter,
                onCloseChapter = closeChapter,
                modifier = Modifier.weight(1f),
            ) { chapter ->
                val chapterScrollState = rememberScrollState()

                DesktopScrollPage(scrollState = if (chapter == null) overviewScrollState else chapterScrollState) {
                    StatsAtlasBody(
                        state = state,
                        chapter = chapter,
                        runAction = runAction,
                        onRecordEvent = onRecordEvent,
                        onWaitingEvent = onWaitingEvent,
                    )
                }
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
private fun StatsAtlasScreenDesktopLightPreview() {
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
private fun StatsAtlasScreenDesktopDarkPreview() {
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
private fun StatsAtlasChapterPageDesktopLightPreview() {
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
