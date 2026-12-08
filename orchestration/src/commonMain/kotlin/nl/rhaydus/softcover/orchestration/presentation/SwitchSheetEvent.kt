package nl.rhaydus.softcover.orchestration.presentation

internal sealed interface SwitchSheetEvent {
    data object SignInClicked : SwitchSheetEvent

    data object SignInCancelled : SwitchSheetEvent

    data object Dismissed : SwitchSheetEvent
}
