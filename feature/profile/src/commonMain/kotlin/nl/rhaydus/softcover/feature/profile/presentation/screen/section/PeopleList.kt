package nl.rhaydus.softcover.feature.profile.presentation.screen.section

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import nl.rhaydus.designsystem.component.RhaydusButton
import nl.rhaydus.designsystem.model.ButtonSize
import nl.rhaydus.designsystem.model.ButtonStyle
import nl.rhaydus.designsystem.motion.playDecorativeMotion
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.header.PageMasthead
import nl.rhaydus.softcover.core.component.person.PersonRow
import nl.rhaydus.softcover.core.component.person.PersonRowEvent
import nl.rhaydus.softcover.core.component.text.SoftcoverText
import nl.rhaydus.softcover.core.designsystem.presentation.icon.SoftcoverIcon
import nl.rhaydus.softcover.core.designsystem.presentation.icon.drawableIconResource
import nl.rhaydus.softcover.core.designsystem.presentation.theme.editorialTypography
import nl.rhaydus.softcover.feature.profile.presentation.action.OnAddPersonOpenAction
import nl.rhaydus.softcover.feature.profile.presentation.action.OnPersonTappedAction
import nl.rhaydus.softcover.feature.profile.presentation.action.PeopleAction
import nl.rhaydus.softcover.feature.profile.presentation.state.PeopleContentUiModel

internal fun LazyListScope.peopleList(
    content: PeopleContentUiModel,
    runAction: (PeopleAction) -> Unit,
) {
    item(key = "masthead") {
        PageMasthead(model = content.masthead)
    }

    item(key = "add") {
        Spacer(modifier = Modifier.height(Spacing.md))

        AddPersonButton(
            label = content.addLabel,
            onClick = { runAction(OnAddPersonOpenAction()) },
        )

        Spacer(modifier = Modifier.height(Spacing.md))
    }

    items(
        items = content.rows,
        key = { it.key },
    ) { row ->
        PersonRow(
            model = row,
            onEvent = { event ->
                if (event is PersonRowEvent.Clicked) runAction(OnPersonTappedAction(recommenderId = event.key))
            },
            modifier = Modifier.placement(scope = this),
        )
    }

    if (content.footnote != null) {
        item(key = "footnote") {
            Spacer(modifier = Modifier.height(Spacing.md))

            SoftcoverText(
                text = content.footnote,
                style = MaterialTheme.editorialTypography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.placement(scope = this),
            )
        }
    }
}

@Composable
private fun Modifier.placement(scope: LazyItemScope): Modifier =
    if (playDecorativeMotion()) with(scope) { this@placement.animateItem() } else this

@Composable
private fun AddPersonButton(
    label: String,
    onClick: () -> Unit,
) {
    RhaydusButton(
        style = ButtonStyle.OUTLINED,
        onClick = onClick,
        size = ButtonSize.M,
    ) {
        val icon = drawableIconResource(
            icon = SoftcoverIcon.Add,
            contentDescription = "",
        )

        Icon(
            painter = icon.getIconPainter(),
            contentDescription = null,
            modifier = Modifier.size(ButtonSize.M.iconSize),
        )

        Spacer(modifier = Modifier.width(ButtonSize.M.iconSpacing))

        SoftcoverText(text = label)
    }
}
