package nl.rhaydus.softcover.feature.profile.presentation.event

import nl.rhaydus.toad.UiEvent

internal sealed interface RecommenderEvent : UiEvent {
    class NavigateBack : RecommenderEvent
}
