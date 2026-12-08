package nl.rhaydus.softcover.core.profile.domain.model

data class TraitRating<T>(
    val trait: T,
    val bookCount: Int,
    val averageTenths: Int,
)
