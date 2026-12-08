package nl.rhaydus.softcover.core.corpus.data.mapper

import nl.rhaydus.softcover.core.database.model.BookRecommendationEntity
import nl.rhaydus.softcover.core.database.model.RecommenderEntity
import nl.rhaydus.softcover.core.domain.model.BookRecommendation
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.domain.model.recommenderNameKey

internal fun String.cleanedName(): String {
    val trimmed = trim()
    require(trimmed.isNotEmpty()) { "A recommender name must not be blank" }

    return trimmed
}

internal fun String?.cleanedNote(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

internal fun RecommenderEntity.toDomain(): Recommender = Recommender(
    id = id,
    name = name,
    note = note,
)

internal fun Recommender.toEntity(): RecommenderEntity {
    val cleanedName = name.cleanedName()

    return RecommenderEntity(
        id = id,
        name = cleanedName,
        nameKey = recommenderNameKey(cleanedName),
        note = note.cleanedNote(),
    )
}

internal fun BookRecommendationEntity.toDomain(): BookRecommendation = BookRecommendation(
    bookId = bookId,
    recommenderId = recommenderId,
    note = note,
)
