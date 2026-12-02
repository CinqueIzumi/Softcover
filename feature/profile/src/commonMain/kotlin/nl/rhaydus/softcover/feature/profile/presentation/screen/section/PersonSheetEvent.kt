package nl.rhaydus.softcover.feature.profile.presentation.screen.section

import nl.rhaydus.softcover.core.component.person.PersonFormEvent

internal sealed interface PersonSheetEvent {
    data class FieldChanged(val event: PersonFormEvent) : PersonSheetEvent

    data object SaveClicked : PersonSheetEvent

    data object RemoveClicked : PersonSheetEvent

    data object RemoveConfirmed : PersonSheetEvent

    data object Kept : PersonSheetEvent

    data object Dismissed : PersonSheetEvent
}
