package nl.rhaydus.softcover.feature.book_detail.presentation.mapper

import nl.rhaydus.softcover.core.domain.model.BookRecommendation
import nl.rhaydus.softcover.core.domain.model.Recommender

internal const val RECOMMENDED_BY_ROW_KEY = "recommended-by"
internal const val RECOMMEND_SEARCH_KEY = "recommend-search"

internal fun recommenderKey(id: Long): String = "recommender-$id"

internal fun addedPersonKey(index: Int): String = "added-$index"

internal fun recommendNoteFieldKey(personKey: String): String = "recommend-note-$personKey"

internal fun recommendationCounts(
    recommendations: List<BookRecommendation>,
    libraryBookIds: Set<Int>,
): Map<Long, Int> = recommendations
    .filter { it.bookId in libraryBookIds }
    .groupingBy { it.recommenderId }
    .eachCount()

internal fun List<Recommender>.orderedByCount(counts: Map<Long, Int>): List<Recommender> = sortedWith(
    compareByDescending<Recommender> { counts[it.id] ?: 0 }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name },
)
