package nl.rhaydus.softcover.feature.profile.presentation.event

import nl.rhaydus.softcover.core.component.haptics.Feedback
import nl.rhaydus.softcover.core.component.haptics.FeedbackEvent
import nl.rhaydus.toad.UiEvent

internal sealed interface PeopleEvent : UiEvent {
    data class OpenRecommender(val recommenderId: Long) : PeopleEvent

    class PersonAdded : PeopleEvent, FeedbackEvent {
        override val feedback = Feedback.Routine
    }
}
