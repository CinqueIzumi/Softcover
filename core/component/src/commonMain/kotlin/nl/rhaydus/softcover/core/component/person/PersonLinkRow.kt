package nl.rhaydus.softcover.core.component.person

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nl.rhaydus.designsystem.modifier.pointerHandCursor
import nl.rhaydus.designsystem.modifier.pressScaleClickable
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.lists.TrailingChevron
import nl.rhaydus.softcover.core.component.text.SoftcoverText
import nl.rhaydus.softcover.core.designsystem.presentation.theme.editorialTypography

@Composable
internal fun <K> PersonLinkRow(
    model: PersonRowUiModel.Link<K>,
    onEvent: (PersonRowEvent<K>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val typography = MaterialTheme.editorialTypography

    Row(
        modifier = modifier
            .fillMaxWidth()
            .pointerHandCursor()
            .pressScaleClickable(
                onClick = { onEvent(PersonRowEvent.Clicked(key = model.key)) },
                enabled = model.isLoading.not(),
            )
            .padding(vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        PersonAvatar(
            initial = model.initial,
            size = 40.dp,
            style = typography.titleMedium,
            isLoading = model.isLoading,
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
        ) {
            SoftcoverText(
                text = model.name,
                isLoading = model.isLoading,
                standIn = model.name,
                style = typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (model.caption != null) {
                SoftcoverText(
                    text = model.caption,
                    isLoading = model.isLoading,
                    standIn = model.caption,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        TrailingChevron()
    }
}
