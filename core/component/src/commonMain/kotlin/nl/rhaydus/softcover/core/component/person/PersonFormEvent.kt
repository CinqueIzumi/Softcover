package nl.rhaydus.softcover.core.component.person

sealed interface PersonFormEvent {
    data class NameChanged(val text: String) : PersonFormEvent

    data class RelationChanged(val text: String) : PersonFormEvent

    data class NoteChanged(val text: String) : PersonFormEvent
}
