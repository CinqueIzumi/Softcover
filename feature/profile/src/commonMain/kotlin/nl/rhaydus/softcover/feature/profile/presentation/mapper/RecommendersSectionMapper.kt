package nl.rhaydus.softcover.feature.profile.presentation.mapper

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import nl.rhaydus.common.formatDecimalNumber
import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.component.person.PersonRowUiModel
import nl.rhaydus.softcover.core.domain.model.StatsScope
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderRecord
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderStanding
import nl.rhaydus.softcover.core.profile.domain.model.RecommendersInRange
import nl.rhaydus.softcover.core.uibinding.person.personInitial
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasChapter
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommendersSectionUiModel

private const val HEADLINE = "Passed along"
internal const val RECOMMENDERS_FOOTNOTE = "An average appears once 3 of someone's picks are read."
private const val NONE_YET_LINE = "Nobody has passed a book along yet. Note who did from a book's Your copy panel."
private const val STAND_IN_RECOMMENDED = 11
private const val STAND_IN_BASE = 38
private const val STAND_IN_PEOPLE = 4

private val standInRows = listOf(
    "Sam" to "Recommended 5 · Read 4, average 4.2",
    "Book club" to "Recommended 3 · Read 3, average 3.7",
    "Jun from work" to "Recommended 2 · Read 2",
)

internal fun loadingPersonRows(): ImmutableList<PersonRowUiModel.Link<Long>> = standInRows
    .mapIndexed { index, (name, caption) ->
        PersonRowUiModel.Link(
            key = -(index + 1).toLong(),
            name = name,
            initial = name.take(1),
            caption = caption,
            isLoading = true,
        )
    }
    .toImmutableList()

/** A null [recommenders] yields the masked stand-in. */
internal fun recommendersSectionUiModel(
    recommenders: RecommendersInRange?,
    scope: StatsScope,
): RecommendersSectionUiModel {
    if (recommenders == null) return loadingRecommendersSection(scope)

    val phrase = scope.scopePhrase()

    if (recommenders.people.isEmpty()) {
        val emptyLine = if (recommenders.hasAnyRecommendation && phrase != null) {
            "No recommended books $phrase."
        } else {
            NONE_YET_LINE
        }

        return RecommendersSectionUiModel(
            header = recommendersHeader(description = emptyLine),
            rows = persistentListOf(),
            footnote = null,
        )
    }

    return RecommendersSectionUiModel(
        header = recommendersHeader(
            description = description(
                recommended = recommenders.recommendedBookCount,
                base = recommenders.baseCount,
                people = recommenders.people.size,
                phrase = phrase,
            ),
        ),
        rows = recommenders.people.map { it.toRow() }.toImmutableList(),
        footnote = RECOMMENDERS_FOOTNOTE,
    )
}

private fun recommendersHeader(description: String): SectionHeaderUiModel.Section = SectionHeaderUiModel.Section(
    eyebrow = atlasChapterEyebrow(AtlasChapter.RECOMMENDERS_AND_SPENDING),
    headline = HEADLINE,
    description = description,
)

private fun description(
    recommended: Int,
    base: Int,
    people: Int,
    phrase: String?,
): String {
    val books = if (base == 1) "book" else "books"
    val persons = if (people == 1) "person" else "people"
    val scoped = phrase?.let { " $it" }.orEmpty()

    return "$recommended of your $base $books$scoped came recommended, from $people $persons. " +
        "Ordered by how many they suggested."
}

internal fun RecommenderStanding.toRow(): PersonRowUiModel.Link<Long> = PersonRowUiModel.Link(
    key = recommender.id,
    name = recommender.name,
    initial = personInitial(recommender.name),
    caption = record.caption(),
)

private fun RecommenderRecord.caption(): String {
    if (recommended == 0) return "No books yet"

    val average = averageRating?.let {
        ", average ${formatDecimalNumber(
            value = it,
            fractionDigits = 1,
        )}"
    }.orEmpty()

    val readPart = if (read == 0) "None read yet" else "Read $read$average"

    return "Recommended $recommended · $readPart"
}

private fun loadingRecommendersSection(scope: StatsScope): RecommendersSectionUiModel = RecommendersSectionUiModel(
    header = recommendersHeader(
        description = description(
            recommended = STAND_IN_RECOMMENDED,
            base = STAND_IN_BASE,
            people = STAND_IN_PEOPLE,
            phrase = scope.scopePhrase(),
        ),
    ).copy(isLoading = true),
    rows = loadingPersonRows(),
    footnote = null,
)
