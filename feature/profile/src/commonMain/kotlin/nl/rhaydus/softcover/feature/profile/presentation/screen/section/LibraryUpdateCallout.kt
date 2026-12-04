package nl.rhaydus.softcover.feature.profile.presentation.screen.section

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import nl.rhaydus.softcover.core.component.callout.Callout
import nl.rhaydus.softcover.core.component.callout.CalloutUiModel

@Composable
internal fun LibraryUpdateCallout(
    model: CalloutUiModel?,
    spacingBelow: Dp,
    modifier: Modifier = Modifier,
) {
    val motionScheme = MaterialTheme.motionScheme

    AnimatedContent(
        targetState = model,
        contentKey = { callout -> callout != null },
        transitionSpec = {
            fadeIn(animationSpec = motionScheme.defaultEffectsSpec()) togetherWith
                fadeOut(animationSpec = motionScheme.defaultEffectsSpec()) using
                SizeTransform(
                    clip = true,
                    sizeAnimationSpec = { _, _ -> motionScheme.defaultSpatialSpec() },
                )
        },
        modifier = modifier,
        label = "libraryUpdateCallout",
    ) { callout ->
        if (callout != null) {
            Column {
                Callout(
                    model = callout,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(spacingBelow))
            }
        }
    }
}
