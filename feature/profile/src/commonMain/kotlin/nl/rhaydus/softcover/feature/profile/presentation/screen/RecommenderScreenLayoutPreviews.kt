package nl.rhaydus.softcover.feature.profile.presentation.screen

import kotlinx.collections.immutable.persistentSetOf
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.profile.domain.model.RecommendedBook
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderPage
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderRecord
import nl.rhaydus.softcover.feature.profile.presentation.mapper.recommenderBookSet
import nl.rhaydus.softcover.feature.profile.presentation.mapper.recommenderContentUiModel
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.previewRecordBook
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderUiState

private val PreviewTitles = listOf(
    "Piranesi",
    "The Left Hand of Darkness",
    "Middlemarch",
    "The Mountain in the Sea",
    "Hyperion",
    "Kindred",
    "Emma",
)

private fun previewPick(
    index: Int,
    note: String? = null,
    rating: Double? = null,
) = RecommendedBook(
    book = previewRecordBook(
        id = 300 + index,
        title = PreviewTitles[index % PreviewTitles.size],
    ),
    note = note,
    rating = rating,
)

private val PreviewPage = RecommenderPage(
    recommender = Recommender(
        id = 1,
        name = "Sam",
        note = "A friend from the old book club",
    ),
    record = RecommenderRecord(
        recommended = 12,
        read = 5,
        averageRating = 4.2,
        stillOnYourList = 7,
    ),
    stillOnYourList = List(7) { index ->
        previewPick(
            index = index,
            note = if (index == 0) "The last 100 pages are worth it." else null,
        )
    },
    read = List(5) { index ->
        previewPick(
            index = index,
            rating = if (index == 4) null else 4.5 - index * 0.5,
        )
    },
    didNotFinish = emptyList(),
)

internal val RecommenderPreviewState = RecommenderUiState(
    page = PreviewPage,
    expandedGroups = persistentSetOf(),
    content = recommenderContentUiModel(
        page = PreviewPage,
        expanded = emptySet(),
    ),
    books = recommenderBookSet(PreviewPage),
)
