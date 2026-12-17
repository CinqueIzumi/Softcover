package nl.rhaydus.softcover.core.database.privaterecord.model

data class PrivateNewRecommenderLink(
    val recommender: PrivateRecommenderEntity,
    val note: String?,
)
