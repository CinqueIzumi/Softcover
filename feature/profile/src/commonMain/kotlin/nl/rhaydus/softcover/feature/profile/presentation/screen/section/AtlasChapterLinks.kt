package nl.rhaydus.softcover.feature.profile.presentation.screen.section

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import nl.rhaydus.designsystem.modifier.pressScaleClickable
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.text.SoftcoverText
import nl.rhaydus.softcover.core.designsystem.presentation.icon.SoftcoverIcon
import nl.rhaydus.softcover.core.designsystem.presentation.icon.drawableIconResource
import nl.rhaydus.softcover.core.designsystem.presentation.theme.editorialTypography
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasChapter
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasChapterLinkUiModel
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasChapterLinksUiModel

@Composable
internal fun AtlasChapterLinks(
    links: AtlasChapterLinksUiModel,
    onOpen: (AtlasChapter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Row(modifier = Modifier.weight(1f)) {
                links.previous?.let { link ->
                    ChapterLink(
                        link = link,
                        isNext = false,
                        onClick = { onOpen(link.chapter) },
                    )
                }
            }

            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.End,
            ) {
                links.next?.let { link ->
                    ChapterLink(
                        link = link,
                        isNext = true,
                        onClick = { onOpen(link.chapter) },
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun ChapterLink(
    link: AtlasChapterLinkUiModel,
    isNext: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .pressScaleClickable(onClick = onClick)
            .padding(vertical = Spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(
            space = Spacing.xxs,
            alignment = if (isNext) Alignment.End else Alignment.Start,
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isNext.not()) {
            LinkChevron(icon = SoftcoverIcon.KeyboardArrowLeft)
        }

        Column(
            modifier = Modifier.weight(
                weight = 1f,
                fill = false,
            ),
            horizontalAlignment = if (isNext) Alignment.End else Alignment.Start,
        ) {
            SoftcoverText(
                text = link.eyebrow.uppercase(),
                style = MaterialTheme.editorialTypography.eyebrowSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(Spacing.xxxs))

            SoftcoverText(
                text = link.title,
                style = MaterialTheme.editorialTypography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = if (isNext) TextAlign.End else TextAlign.Start,
            )
        }

        if (isNext) {
            LinkChevron(icon = SoftcoverIcon.KeyboardArrowRight)
        }
    }
}

@Composable
private fun LinkChevron(icon: SoftcoverIcon) {
    val chevron = drawableIconResource(
        icon = icon,
        contentDescription = "",
    )

    Icon(
        painter = chevron.getIconPainter(),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
