package nl.rhaydus.softcover.feature.profile.presentation.screen.section

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasChapter

private const val SLIDE_DIVISOR = 4

/** The overview while [openChapter] is null, else that chapter; pages slide in the direction of reading order. */
@Composable
internal fun AtlasPages(
    openChapter: AtlasChapter?,
    onCloseChapter: () -> Unit,
    modifier: Modifier = Modifier,
    page: @Composable (AtlasChapter?) -> Unit,
) {
    val backState = rememberNavigationEventState(NavigationEventInfo.None)

    NavigationBackHandler(
        state = backState,
        isBackEnabled = openChapter != null,
        onBackCancelled = {},
        onBackCompleted = onCloseChapter,
    )

    val slideSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val fadeSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    AnimatedContent(
        targetState = openChapter,
        modifier = modifier,
        transitionSpec = {
            val forward = targetState.position() > initialState.position()
            val sign = if (forward) 1 else -1

            (
                slideInHorizontally(slideSpec) { sign * it / SLIDE_DIVISOR } +
                    fadeIn(fadeSpec)
            ) togetherWith (
                slideOutHorizontally(slideSpec) { -sign * it / SLIDE_DIVISOR } +
                    fadeOut(fadeSpec)
            )
        },
        label = "AtlasPages",
    ) { chapter ->
        page(chapter)
    }
}

private fun AtlasChapter?.position(): Int = this?.ordinal ?: -1
