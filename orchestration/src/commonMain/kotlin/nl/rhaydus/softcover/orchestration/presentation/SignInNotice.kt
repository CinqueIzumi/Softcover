package nl.rhaydus.softcover.orchestration.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import nl.rhaydus.softcover.core.component.text.SoftcoverText
import nl.rhaydus.softcover.core.designsystem.presentation.theme.editorialTypography

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SignInNotice(
    text: String?,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.error,
) {
    val noticeSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    AnimatedContent(
        targetState = text,
        modifier = modifier,
        transitionSpec = {
            fadeIn(animationSpec = noticeSpec) togetherWith fadeOut(animationSpec = noticeSpec)
        },
        label = "SignInNotice",
    ) { notice ->
        if (notice != null) {
            SoftcoverText(
                text = notice,
                style = MaterialTheme.editorialTypography.bodySmall,
                color = color,
            )
        }
    }
}
