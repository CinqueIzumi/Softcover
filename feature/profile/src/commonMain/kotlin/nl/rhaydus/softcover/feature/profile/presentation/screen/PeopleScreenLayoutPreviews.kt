package nl.rhaydus.softcover.feature.profile.presentation.screen

import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderRecord
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderStanding
import nl.rhaydus.softcover.feature.profile.presentation.mapper.peopleContentUiModel
import nl.rhaydus.softcover.feature.profile.presentation.state.PeopleUiState

private val PreviewStandings = listOf(
    RecommenderStanding(
        recommender = Recommender(
            id = 1,
            name = "Sam",
            note = null,
        ),
        record = RecommenderRecord(
            recommended = 12,
            read = 5,
            averageRating = 4.2,
            stillOnYourList = 7,
        ),
    ),
    RecommenderStanding(
        recommender = Recommender(
            id = 2,
            name = "Book club",
            note = null,
        ),
        record = RecommenderRecord(
            recommended = 2,
            read = 0,
            averageRating = null,
            stillOnYourList = 2,
        ),
    ),
    RecommenderStanding(
        recommender = Recommender(
            id = 3,
            name = "Jun from work",
            note = null,
        ),
        record = RecommenderRecord(
            recommended = 0,
            read = 0,
            averageRating = null,
            stillOnYourList = 0,
        ),
    ),
)

internal val PeoplePreviewState = PeopleUiState(content = peopleContentUiModel(standings = PreviewStandings))
