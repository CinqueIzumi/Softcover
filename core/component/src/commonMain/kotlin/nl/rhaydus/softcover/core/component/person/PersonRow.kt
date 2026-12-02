package nl.rhaydus.softcover.core.component.person

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun <K> PersonRow(
    model: PersonRowUiModel<K>,
    onEvent: (PersonRowEvent<K>) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (model) {
        is PersonRowUiModel.Pick -> PersonPickRow(
            model = model,
            onEvent = onEvent,
            modifier = modifier,
        )

        is PersonRowUiModel.Link -> PersonLinkRow(
            model = model,
            onEvent = onEvent,
            modifier = modifier,
        )
    }
}
