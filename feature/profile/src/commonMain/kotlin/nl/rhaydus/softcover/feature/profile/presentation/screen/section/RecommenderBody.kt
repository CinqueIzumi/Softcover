package nl.rhaydus.softcover.feature.profile.presentation.screen.section

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.bookcard.BookCardEvent
import nl.rhaydus.softcover.core.component.header.PageMasthead
import nl.rhaydus.softcover.core.component.text.SoftcoverText
import nl.rhaydus.softcover.core.designsystem.presentation.theme.editorialTypography
import nl.rhaydus.softcover.feature.profile.presentation.action.RecommenderAction
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderContentUiModel

@Composable
internal fun RecommenderBody(
    content: RecommenderContentUiModel,
    runAction: (RecommenderAction) -> Unit,
    onBookCardEvent: (BookCardEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        PageMasthead(model = content.masthead)

        if (content.note != null) {
            Spacer(modifier = Modifier.height(Spacing.xs))

            SoftcoverText(
                text = content.note,
                style = MaterialTheme.editorialTypography.body.copy(fontStyle = FontStyle.Italic),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(modifier = Modifier.height(Spacing.xs))

        SoftcoverText(
            text = content.recordLine,
            style = MaterialTheme.editorialTypography.body,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        content.groups.forEach { group ->
            Spacer(modifier = Modifier.height(Spacing.section))

            RecommenderGroupSection(
                model = group,
                runAction = runAction,
                onBookCardEvent = onBookCardEvent,
            )
        }
    }
}
