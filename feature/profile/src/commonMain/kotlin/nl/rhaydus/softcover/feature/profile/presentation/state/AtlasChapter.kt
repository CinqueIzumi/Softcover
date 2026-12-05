package nl.rhaydus.softcover.feature.profile.presentation.state

/**
 * The atlas's chapters; declaration order is reading order.
 */
internal enum class AtlasChapter(
    val number: String,
    val title: String,
) {
    YEAR_AT_A_GLANCE(
        number = "01",
        title = "A year at a glance",
    ),
    SEASONS_AND_RECORDS(
        number = "02",
        title = "Seasons and records",
    ),
    GENRES_AND_HOW_YOU_READ(
        number = "03",
        title = "Genres and how you read",
    ),
    YOUR_RATINGS(
        number = "04",
        title = "Your ratings",
    ),
    YOUR_READING_LIST(
        number = "05",
        title = "Your reading list",
    ),
    IN_YOUR_WORDS(
        number = "06",
        title = "In your words",
    ),
    RECOMMENDERS_AND_SPENDING(
        number = "07",
        title = "Recommenders and spending",
    ),
    DIVERSITY_AND_PUBLICATION(
        number = "08",
        title = "Diversity and publication",
    ),
}
