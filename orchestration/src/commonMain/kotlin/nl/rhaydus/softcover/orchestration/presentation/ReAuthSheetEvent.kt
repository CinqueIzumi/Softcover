package nl.rhaydus.softcover.orchestration.presentation

internal sealed interface ReAuthSheetEvent {
    data object Submitted : ReAuthSheetEvent

    data object SignInCancelled : ReAuthSheetEvent

    data object LoggedOut : ReAuthSheetEvent

    data object Dismissed : ReAuthSheetEvent
}
