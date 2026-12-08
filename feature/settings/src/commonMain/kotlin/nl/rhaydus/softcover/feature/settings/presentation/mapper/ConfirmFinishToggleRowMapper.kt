package nl.rhaydus.softcover.feature.settings.presentation.mapper

import nl.rhaydus.softcover.core.component.control.ToggleRowUiModel
import nl.rhaydus.softcover.core.component.control.ToggleRowVariant
import nl.rhaydus.softcover.feature.settings.presentation.model.ConfirmFinishToggle

internal fun confirmFinishToggleRowFor(confirmFinishChecked: Boolean): ToggleRowUiModel<ConfirmFinishToggle> = ToggleRowUiModel(
    key = ConfirmFinishToggle.CONFIRM_FINISHED_BOOKS,
    title = "Confirm finished books",
    gloss = "Ask before a progress update marks a book read",
    checked = confirmFinishChecked,
    variant = ToggleRowVariant.Inset,
)
