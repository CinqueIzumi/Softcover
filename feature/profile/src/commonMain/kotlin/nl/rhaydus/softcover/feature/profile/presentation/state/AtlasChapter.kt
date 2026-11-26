package nl.rhaydus.softcover.feature.profile.presentation.state

/**
 * The atlas's chapters in reading order. A [number] is fixed per chapter from the design's chapter list,
 * not by position, so a gap is a chapter the atlas does not have yet.
 */
internal enum class AtlasChapter(
    val number: String,
    val title: String,
    val caption: String,
) {
    YEAR_AT_A_GLANCE(
        number = "01",
        title = "A year at a glance",
        caption = "Every day you read, and when.",
    ),
    SEASONS_AND_RECORDS(
        number = "02",
        title = "Seasons and records",
        caption = "Pages by month, authors and records.",
    ),
    GENRES_AND_HOW_YOU_READ(
        number = "03",
        title = "Genres and how you read",
        caption = "What you reach for, and how it reads.",
    ),
    YOUR_RATINGS(
        number = "04",
        title = "Your ratings",
        caption = "Your stars against what you graded.",
    ),
    YOUR_READING_LIST(
        number = "05",
        title = "Your reading list",
        caption = "What waits, and what you set aside.",
    ),
    IN_YOUR_WORDS(
        number = "06",
        title = "In your words",
        caption = "Reviews, quotes and your own tags.",
    ),
    RECOMMENDERS_AND_SPENDING(
        number = "07",
        title = "Recommenders and spending",
        caption = "Whose picks you read, and the cost.",
    ),
    DIVERSITY_AND_PUBLICATION(
        number = "08",
        title = "Diversity and publication",
        caption = "Whose stories, which languages, when.",
    ),

    /** Numbered 99, because it goes when the real chapters replace it. */
    TEMPORARY(
        number = "99",
        title = "Temporary",
        caption = "Year by year and favourites.",
    ),
}
