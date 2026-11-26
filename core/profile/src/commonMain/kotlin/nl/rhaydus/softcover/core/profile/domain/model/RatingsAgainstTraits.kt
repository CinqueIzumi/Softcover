package nl.rhaydus.softcover.core.profile.domain.model

import nl.rhaydus.softcover.core.domain.model.MoodWord
import nl.rhaydus.softcover.core.domain.model.Pace

data class RatingsAgainstTraits(
    val ratedAndGraded: Int,
    val kinds: TraitRatings<BookKind>,
    val paces: TraitRatings<Pace>,
    val moods: TraitRatings<MoodWord>,
)
