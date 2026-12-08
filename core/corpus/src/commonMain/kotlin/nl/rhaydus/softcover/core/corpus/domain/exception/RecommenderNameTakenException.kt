package nl.rhaydus.softcover.core.corpus.domain.exception

class RecommenderNameTakenException(
    val name: String,
) : Exception("Recommender name \"$name\" is already taken")
