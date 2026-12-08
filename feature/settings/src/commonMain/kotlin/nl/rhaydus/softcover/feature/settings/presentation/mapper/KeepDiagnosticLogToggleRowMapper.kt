package nl.rhaydus.softcover.feature.settings.presentation.mapper

import nl.rhaydus.softcover.core.component.control.ToggleRowUiModel
import nl.rhaydus.softcover.core.component.control.ToggleRowVariant
import nl.rhaydus.softcover.feature.settings.presentation.model.DiagnosticLogToggle

internal fun keepDiagnosticLogToggleRowFor(keepLogChecked: Boolean): ToggleRowUiModel<DiagnosticLogToggle> = ToggleRowUiModel(
    key = DiagnosticLogToggle.KEEP_DIAGNOSTIC_LOG,
    title = "Keep a diagnostic log",
    gloss = "Errors, crashes, the screens you open and what you tap, kept on this device. Turning it off deletes the log",
    checked = keepLogChecked,
    variant = ToggleRowVariant.Inset,
)
