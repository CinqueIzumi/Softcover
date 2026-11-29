package nl.rhaydus.softcover.showcase.live.person.event

import nl.rhaydus.toad.UiEvent

internal sealed interface PersonLiveEvent : UiEvent {
    data object NavigateBack : PersonLiveEvent
}
