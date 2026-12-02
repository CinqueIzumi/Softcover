package nl.rhaydus.softcover.feature.profile.presentation.screen.section

import nl.rhaydus.softcover.core.domain.model.Mood
import nl.rhaydus.softcover.core.domain.model.MoodWord
import nl.rhaydus.softcover.core.domain.model.Pace
import nl.rhaydus.softcover.core.profile.domain.model.BookKind
import nl.rhaydus.softcover.core.profile.domain.model.RatingsAgainstTraits
import nl.rhaydus.softcover.core.profile.domain.model.TraitRating
import nl.rhaydus.softcover.core.profile.domain.model.TraitRatings

internal fun profileRatingsAgainstTraitsPreview(): RatingsAgainstTraits = RatingsAgainstTraits(
    ratedAndGraded = 22,
    kinds = TraitRatings(
        groups = listOf(
            TraitRating(
                trait = BookKind.CHARACTER,
                bookCount = 15,
                averageTenths = 43,
            ),
            TraitRating(
                trait = BookKind.PLOT,
                bookCount = 5,
                averageTenths = 36,
            ),
        ),
        leftOut = emptyList(),
    ),
    paces = TraitRatings(
        groups = listOf(
            TraitRating(
                trait = Pace.MODERATE,
                bookCount = 10,
                averageTenths = 42,
            ),
            TraitRating(
                trait = Pace.SLOW,
                bookCount = 4,
                averageTenths = 40,
            ),
            TraitRating(
                trait = Pace.FAST,
                bookCount = 5,
                averageTenths = 34,
            ),
        ),
        leftOut = listOf(
            TraitRating(
                trait = Pace.VARIABLE,
                bookCount = 2,
                averageTenths = 30,
            ),
        ),
    ),
    moods = TraitRatings(
        groups = listOf(
            TraitRating(
                trait = MoodWord.Preset(Mood.Hopeful),
                bookCount = 8,
                averageTenths = 45,
            ),
            TraitRating(
                trait = MoodWord.Preset(Mood.Reflective),
                bookCount = 6,
                averageTenths = 45,
            ),
            TraitRating(
                trait = MoodWord.Preset(Mood.Tense),
                bookCount = 9,
                averageTenths = 39,
            ),
            TraitRating(
                trait = MoodWord.Own("Unsettling"),
                bookCount = 3,
                averageTenths = 32,
            ),
        ),
        leftOut = listOf(
            TraitRating(
                trait = MoodWord.Preset(Mood.Sad),
                bookCount = 2,
                averageTenths = 38,
            ),
            TraitRating(
                trait = MoodWord.Preset(Mood.Funny),
                bookCount = 1,
                averageTenths = 40,
            ),
        ),
    ),
)
