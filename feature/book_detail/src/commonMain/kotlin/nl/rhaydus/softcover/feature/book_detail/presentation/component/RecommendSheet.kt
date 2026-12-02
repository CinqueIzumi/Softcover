package nl.rhaydus.softcover.feature.book_detail.presentation.component

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import nl.rhaydus.designsystem.modifier.pointerHandCursor
import nl.rhaydus.designsystem.modifier.pressScaleClickable
import nl.rhaydus.designsystem.motion.playDecorativeMotion
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.divider.Divider
import nl.rhaydus.softcover.core.component.field.TextField
import nl.rhaydus.softcover.core.component.field.TextFieldEvent
import nl.rhaydus.softcover.core.component.person.PersonForm
import nl.rhaydus.softcover.core.component.person.PersonRow
import nl.rhaydus.softcover.core.component.person.PersonRowEvent
import nl.rhaydus.softcover.core.component.sheet.LazySheetScaffold
import nl.rhaydus.softcover.core.component.sheet.SheetScaffoldEvent
import nl.rhaydus.softcover.core.component.text.SoftcoverText
import nl.rhaydus.softcover.core.designsystem.presentation.icon.SoftcoverIcon
import nl.rhaydus.softcover.core.designsystem.presentation.icon.drawableIconResource
import nl.rhaydus.softcover.feature.book_detail.presentation.action.BookDetailAction
import nl.rhaydus.softcover.feature.book_detail.presentation.action.OnDismissRecommendSheetAction
import nl.rhaydus.softcover.feature.book_detail.presentation.action.OnRecommendAddPersonBackAction
import nl.rhaydus.softcover.feature.book_detail.presentation.action.OnRecommendAddPersonClickedAction
import nl.rhaydus.softcover.feature.book_detail.presentation.action.OnRecommendAddPersonConfirmedAction
import nl.rhaydus.softcover.feature.book_detail.presentation.action.OnRecommendAddPersonFieldChangedAction
import nl.rhaydus.softcover.feature.book_detail.presentation.action.OnRecommendNoteChangedAction
import nl.rhaydus.softcover.feature.book_detail.presentation.action.OnRecommendPersonToggledAction
import nl.rhaydus.softcover.feature.book_detail.presentation.action.OnRecommendQueryChangedAction
import nl.rhaydus.softcover.feature.book_detail.presentation.action.OnSaveRecommendAction
import nl.rhaydus.softcover.feature.book_detail.presentation.state.RecommendBodyUiModel
import nl.rhaydus.softcover.feature.book_detail.presentation.state.RecommendPersonRowUiModel
import nl.rhaydus.softcover.feature.book_detail.presentation.state.RecommendSheetUiModel

@Composable
internal fun RecommendSheet(
    model: RecommendSheetUiModel,
    runAction: (BookDetailAction) -> Unit,
) {
    val body = model.body
    val sizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()

    if (body is RecommendBodyUiModel.AddPerson) {
        NavigationBackHandler(
            state = rememberNavigationEventState(NavigationEventInfo.None),
            onBackCancelled = {},
            onBackCompleted = { runAction(OnRecommendAddPersonBackAction()) },
        )
    }

    LazySheetScaffold(
        model = model.scaffold,
        onEvent = { event ->
            when (event) {
                SheetScaffoldEvent.PrimaryClicked -> runAction(
                    if (body is RecommendBodyUiModel.AddPerson) {
                        OnRecommendAddPersonConfirmedAction()
                    } else {
                        OnSaveRecommendAction()
                    },
                )

                SheetScaffoldEvent.SecondaryClicked -> if (body is RecommendBodyUiModel.AddPerson) {
                    runAction(OnRecommendAddPersonBackAction())
                }

                SheetScaffoldEvent.Dismissed -> runAction(OnDismissRecommendSheetAction())

                SheetScaffoldEvent.HeaderActionClicked -> Unit
            }
        },
        modifier = if (playDecorativeMotion()) Modifier.animateContentSize(animationSpec = sizeSpec) else Modifier,
        pinned = {
            if (body is RecommendBodyUiModel.Pick) {
                RecommendSearch(
                    model = body,
                    runAction = runAction,
                )
            }
        },
    ) {
        when (body) {
            is RecommendBodyUiModel.Pick -> pickItems(
                model = body,
                runAction = runAction,
            )

            is RecommendBodyUiModel.AddPerson -> item(key = "add-person-form") {
                PersonForm(
                    model = body.form,
                    onEvent = { runAction(OnRecommendAddPersonFieldChangedAction(event = it)) },
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.RecommendSearch(
    model: RecommendBodyUiModel.Pick,
    runAction: (BookDetailAction) -> Unit,
) {
    TextField(
        model = model.search,
        onEvent = { event ->
            when (event) {
                is TextFieldEvent.ValueChanged -> runAction(OnRecommendQueryChangedAction(query = event.text))

                is TextFieldEvent.Submitted,
                is TextFieldEvent.TrailingClicked,
                is TextFieldEvent.ShakeEnded -> Unit
            }
        },
    )

    Spacer(modifier = Modifier.height(Spacing.md))
}

private fun LazyListScope.pickItems(
    model: RecommendBodyUiModel.Pick,
    runAction: (BookDetailAction) -> Unit,
) {
    itemsIndexed(items = model.people, key = { _, person -> person.row.key }) { index, person ->
        RecommendPersonItem(
            model = person,
            showDivider = index > 0,
            runAction = runAction,
        )
    }

    item(key = "add-someone") {
        AddSomeoneRow(
            label = model.addLabel,
            onClick = { runAction(OnRecommendAddPersonClickedAction()) },
        )
    }
}

@Composable
private fun RecommendPersonItem(
    model: RecommendPersonRowUiModel,
    showDivider: Boolean,
    runAction: (BookDetailAction) -> Unit,
) {
    Column {
        if (showDivider) Divider()

        PersonRow(
            model = model.row,
            onEvent = { event ->
                when (event) {
                    is PersonRowEvent.Clicked -> runAction(OnRecommendPersonToggledAction(key = event.key))
                }
            },
        )

        Column(modifier = Modifier.fillMaxWidth()) {
            if (model.row.selected) {
                TextField(
                    model = model.note,
                    onEvent = { event ->
                        when (event) {
                            is TextFieldEvent.ValueChanged -> runAction(
                                OnRecommendNoteChangedAction(
                                    key = model.row.key,
                                    text = event.text,
                                ),
                            )

                            is TextFieldEvent.Submitted,
                            is TextFieldEvent.TrailingClicked,
                            is TextFieldEvent.ShakeEnded -> Unit
                        }
                    },
                    modifier = Modifier.padding(bottom = Spacing.sm),
                )
            }
        }
    }
}

@Composable
private fun AddSomeoneRow(
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pointerHandCursor()
            .pressScaleClickable(onClick = onClick)
            .padding(vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        val icon = drawableIconResource(
            icon = SoftcoverIcon.Add,
            contentDescription = "",
        )

        Icon(
            painter = icon.getIconPainter(),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )

        SoftcoverText(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
