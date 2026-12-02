package nl.rhaydus.softcover.core.component.person

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.field.TextField
import nl.rhaydus.softcover.core.component.field.TextFieldEvent
import nl.rhaydus.softcover.core.component.text.SoftcoverText
import nl.rhaydus.softcover.core.designsystem.presentation.theme.editorialTypography

@Composable
fun PersonForm(
    model: PersonFormUiModel,
    onEvent: (PersonFormEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            PersonAvatar(
                initial = model.initial,
                size = 56.dp,
                style = MaterialTheme.editorialTypography.headlineSmall,
            )

            PersonFormGroupBody(
                group = model.name,
                onTextChange = { onEvent(PersonFormEvent.NameChanged(text = it)) },
                modifier = Modifier.weight(1f),
            )
        }

        PersonFormGroupBody(
            group = model.relation,
            onTextChange = { onEvent(PersonFormEvent.RelationChanged(text = it)) },
        )

        if (model.note != null) {
            PersonFormGroupBody(
                group = model.note,
                onTextChange = { onEvent(PersonFormEvent.NoteChanged(text = it)) },
            )
        }
    }
}

@Composable
private fun PersonFormGroupBody(
    group: PersonFormGroup,
    onTextChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        SoftcoverText(
            text = group.label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        TextField(
            model = group.field,
            onEvent = { event ->
                if (event is TextFieldEvent.ValueChanged) onTextChange(event.text)
            },
        )

        if (group.helper != null) {
            SoftcoverText(
                text = group.helper,
                style = MaterialTheme.editorialTypography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
