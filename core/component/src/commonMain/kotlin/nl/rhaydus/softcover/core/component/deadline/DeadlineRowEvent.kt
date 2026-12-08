package nl.rhaydus.softcover.core.component.deadline

sealed interface DeadlineRowEvent {
    data object Clicked : DeadlineRowEvent
}
