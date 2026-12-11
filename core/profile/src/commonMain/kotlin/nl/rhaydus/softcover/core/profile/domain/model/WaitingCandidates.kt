package nl.rhaydus.softcover.core.profile.domain.model

data class WaitingCandidates(
    val onList: WaitingSince?,
    val onShelf: WaitingSince?,
    val ownedListId: Int?,
    val hasUndatedOwned: Boolean,
)
