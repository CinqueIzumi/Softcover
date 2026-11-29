package nl.rhaydus.softcover.feature.profile.presentation.screen.section

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntSize
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import nl.rhaydus.designsystem.component.RhaydusButton
import nl.rhaydus.designsystem.model.ButtonSize
import nl.rhaydus.designsystem.model.ButtonStyle
import nl.rhaydus.designsystem.motion.playDecorativeMotion
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.person.PersonForm
import nl.rhaydus.softcover.core.component.sheet.SheetScaffold
import nl.rhaydus.softcover.core.component.sheet.SheetScaffoldEvent
import nl.rhaydus.softcover.core.component.sheet.SheetSession
import nl.rhaydus.softcover.core.component.sheet.modelOrNull
import nl.rhaydus.softcover.core.component.text.SoftcoverText
import nl.rhaydus.softcover.core.designsystem.presentation.icon.SoftcoverIcon
import nl.rhaydus.softcover.core.designsystem.presentation.icon.drawableIconResource
import nl.rhaydus.softcover.feature.profile.presentation.state.PersonSheetBodyUiModel
import nl.rhaydus.softcover.feature.profile.presentation.state.PersonSheetResult
import nl.rhaydus.softcover.feature.profile.presentation.state.PersonSheetUiModel

@Composable
internal fun PersonSheet(
    session: SheetSession<PersonSheetUiModel, PersonSheetResult>,
    onEvent: (PersonSheetEvent) -> Unit,
) {
    val model = session.modelOrNull ?: return

    val body = model.body

    val sizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()

    if (body is PersonSheetBodyUiModel.Confirm) {
        NavigationBackHandler(
            state = rememberNavigationEventState(NavigationEventInfo.None),
            onBackCancelled = {},
            onBackCompleted = { onEvent(PersonSheetEvent.Kept) },
        )
    }

    SheetScaffold(
        model = model.scaffold,
        onEvent = { event ->
            when (event) {
                SheetScaffoldEvent.PrimaryClicked -> onEvent(
                    if (body is PersonSheetBodyUiModel.Confirm) {
                        PersonSheetEvent.RemoveConfirmed
                    } else {
                        PersonSheetEvent.SaveClicked
                    },
                )

                SheetScaffoldEvent.SecondaryClicked -> if (body is PersonSheetBodyUiModel.Confirm) {
                    onEvent(PersonSheetEvent.Kept)
                }

                SheetScaffoldEvent.Dismissed -> onEvent(PersonSheetEvent.Dismissed)

                SheetScaffoldEvent.HeaderActionClicked -> Unit
            }
        },
        modifier = if (playDecorativeMotion()) Modifier.animateContentSize(animationSpec = sizeSpec) else Modifier,
    ) {
        when (body) {
            is PersonSheetBodyUiModel.Edit -> {
                PersonForm(
                    model = body.form,
                    onEvent = { onEvent(PersonSheetEvent.FieldChanged(event = it)) },
                )

                Spacer(modifier = Modifier.height(Spacing.md))

                RemovePersonButton(
                    label = body.removeLabel,
                    onClick = { onEvent(PersonSheetEvent.RemoveClicked) },
                )
            }

            is PersonSheetBodyUiModel.Add -> PersonForm(
                model = body.form,
                onEvent = { onEvent(PersonSheetEvent.FieldChanged(event = it)) },
            )

            PersonSheetBodyUiModel.Confirm -> Unit
        }
    }
}

@Composable
private fun RemovePersonButton(
    label: String,
    onClick: () -> Unit,
) {
    RhaydusButton(
        style = ButtonStyle.TEXT,
        onClick = onClick,
        size = ButtonSize.M,
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.error) {
            val icon = drawableIconResource(
                icon = SoftcoverIcon.Delete,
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
}
