package nl.rhaydus.softcover.core.domain.model

sealed interface PickedPerson {
    data class Existing(val id: Long) : PickedPerson

    data class New(val person: NewRecommender) : PickedPerson
}
