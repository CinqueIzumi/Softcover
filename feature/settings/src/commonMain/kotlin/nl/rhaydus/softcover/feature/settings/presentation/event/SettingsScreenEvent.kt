package nl.rhaydus.softcover.feature.settings.presentation.event

import nl.rhaydus.toad.UiEvent

internal sealed interface SettingsScreenEvent : UiEvent {
    data class ShareDiagnosticLog(
        val fileName: String,
        val report: String,
    ) : SettingsScreenEvent
}
