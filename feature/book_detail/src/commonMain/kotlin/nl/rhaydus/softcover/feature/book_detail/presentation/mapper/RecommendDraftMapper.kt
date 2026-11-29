package nl.rhaydus.softcover.feature.book_detail.presentation.mapper

import nl.rhaydus.softcover.core.component.person.PersonFormEvent
import nl.rhaydus.softcover.core.domain.model.BookRecommendation
import nl.rhaydus.softcover.core.domain.model.NewRecommender
import nl.rhaydus.softcover.core.domain.model.PickedPerson
import nl.rhaydus.softcover.core.domain.model.RecommendationPick
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.domain.model.recommenderNameKey
import nl.rhaydus.softcover.feature.book_detail.presentation.state.RecommendAddedPerson
import nl.rhaydus.softcover.feature.book_detail.presentation.state.RecommendBody
import nl.rhaydus.softcover.feature.book_detail.presentation.state.RecommendDraft
import nl.rhaydus.softcover.feature.book_detail.presentation.state.RecommendationsSave

internal fun List<BookRecommendation>.toRecommendDraft(): RecommendDraft = RecommendDraft(
    selectedKeys = map { recommenderKey(it.recommenderId) }.toSet(),
    notes = mapNotNull { recommendation ->
        recommendation.note?.let { recommenderKey(recommendation.recommenderId) to it }
    }.toMap(),
    addedPeople = emptyList(),
    body = RecommendBody.Pick(query = ""),
)

internal fun RecommendDraft.withQuery(query: String): RecommendDraft = copy(body = RecommendBody.Pick(query = query))

internal fun RecommendDraft.withPersonToggled(key: String): RecommendDraft = copy(
    selectedKeys = if (key in selectedKeys) selectedKeys - key else selectedKeys + key,
)

internal fun RecommendDraft.withNote(
    key: String,
    text: String,
): RecommendDraft = copy(notes = notes + (key to text))

internal fun RecommendDraft.withAddPersonStarted(): RecommendDraft {
    val pick = body as? RecommendBody.Pick ?: return this

    return copy(
        body = RecommendBody.AddPerson(
            name = pick.query.trim(),
            relation = "",
            note = "",
            query = pick.query,
        ),
    )
}

internal fun RecommendDraft.withAddPersonEvent(event: PersonFormEvent): RecommendDraft {
    val add = body as? RecommendBody.AddPerson ?: return this

    return copy(
        body = when (event) {
            is PersonFormEvent.NameChanged -> add.copy(name = event.text)

            is PersonFormEvent.RelationChanged -> add.copy(relation = event.text)

            is PersonFormEvent.NoteChanged -> add.copy(note = event.text)
        },
    )
}

internal fun RecommendDraft.withAddPersonBack(): RecommendDraft {
    val add = body as? RecommendBody.AddPerson ?: return this

    return copy(body = RecommendBody.Pick(query = add.query))
}

internal fun RecommendDraft.hasPersonNamed(
    name: String,
    recommenders: List<Recommender>,
): Boolean {
    val key = recommenderNameKey(name)

    val addedHere = addedPeople.any { recommenderNameKey(it.name) == key }

    val saved = recommenders.any { recommenderNameKey(it.name) == key }

    return addedHere || saved
}

internal fun RecommendDraft.withAddPersonConfirmed(recommenders: List<Recommender>): RecommendDraft {
    val add = body as? RecommendBody.AddPerson ?: return this

    val name = add.name.trim()

    if (name.isEmpty()) return this

    val nameTaken = hasPersonNamed(
        name = name,
        recommenders = recommenders,
    )

    if (nameTaken) return this

    val key = addedPersonKey(index = addedPeople.size)

    return copy(
        selectedKeys = selectedKeys + key,
        notes = notes + (key to add.note),
        addedPeople = addedPeople + RecommendAddedPerson(
            key = key,
            name = name,
            relation = add.relation,
        ),
        body = RecommendBody.Pick(query = ""),
    )
}

internal fun RecommendDraft.toRecommendationsSave(orderedRecommenders: List<Recommender>): RecommendationsSave {
    val (selectedPeople, unselectedPeople) = addedPeople.partition { it.key in selectedKeys }

    val added = selectedPeople.map { person ->
        RecommendationPick(
            person = PickedPerson.New(person = person.toNewRecommender()),
            note = notes[person.key].toNullIfBlank(),
        )
    }

    val existing = orderedRecommenders
        .filter { recommenderKey(it.id) in selectedKeys }
        .map { recommender ->
            RecommendationPick(
                person = PickedPerson.Existing(id = recommender.id),
                note = notes[recommenderKey(recommender.id)].toNullIfBlank(),
            )
        }

    return RecommendationsSave(
        picks = added + existing,
        unpickedPeople = unselectedPeople.map { it.toNewRecommender() },
    )
}

private fun RecommendAddedPerson.toNewRecommender(): NewRecommender = NewRecommender(
    name = name,
    note = relation.toNullIfBlank(),
)

private fun String?.toNullIfBlank(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
