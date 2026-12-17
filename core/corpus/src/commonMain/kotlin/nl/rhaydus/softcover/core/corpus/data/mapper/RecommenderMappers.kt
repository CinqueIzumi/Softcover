package nl.rhaydus.softcover.core.corpus.data.mapper

import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookRecommendationEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateRecommenderEntity
import nl.rhaydus.softcover.core.domain.model.BookRecommendation
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.domain.model.recommenderNameKey

internal fun String.cleanedName(): String {
    val trimmed = trim()
    require(trimmed.isNotEmpty()) { "A recommender name must not be blank" }

    return trimmed
}

internal fun String?.cleanedNote(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

internal fun PrivateRecommenderEntity.toDomain(): Recommender = Recommender(
    id = id,
    name = name,
    note = note,
)

internal fun Recommender.toEntity(userId: Int): PrivateRecommenderEntity {
    val cleanedName = name.cleanedName()

    return PrivateRecommenderEntity(
        id = id,
        userId = userId,
        name = cleanedName,
        nameKey = recommenderNameKey(cleanedName),
        note = note.cleanedNote(),
    )
}

internal fun PrivateBookRecommendationEntity.toDomain(): BookRecommendation = BookRecommendation(
    bookId = bookId,
    recommenderId = recommenderId,
    note = note,
)
