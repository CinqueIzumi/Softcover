package nl.rhaydus.softcover.core.corpus.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.corpus.data.datasource.RecommendersLocalDataSource
import nl.rhaydus.softcover.core.corpus.data.mapper.cleanedName
import nl.rhaydus.softcover.core.corpus.data.mapper.cleanedNote
import nl.rhaydus.softcover.core.corpus.data.mapper.toDomain
import nl.rhaydus.softcover.core.corpus.data.mapper.toEntity
import nl.rhaydus.softcover.core.corpus.domain.exception.RecommenderNameTakenException
import nl.rhaydus.softcover.core.corpus.domain.repository.RecommendersRepository
import nl.rhaydus.softcover.core.database.model.BookRecommendationEntity
import nl.rhaydus.softcover.core.database.model.NewRecommenderLink
import nl.rhaydus.softcover.core.database.model.RecommenderEntity
import nl.rhaydus.softcover.core.domain.model.BookRecommendation
import nl.rhaydus.softcover.core.domain.model.NewRecommender
import nl.rhaydus.softcover.core.domain.model.PickedPerson
import nl.rhaydus.softcover.core.domain.model.RecommendationPick
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.domain.model.recommenderNameKey

internal class RecommendersRepositoryImpl(
    private val localDataSource: RecommendersLocalDataSource,
) : RecommendersRepository {
    override fun observeAll(): Flow<List<Recommender>> = localDataSource.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    override fun observe(id: Long): Flow<Recommender?> = localDataSource.observe(id = id).map { it?.toDomain() }

    override fun observeAllBookRecommendations(): Flow<List<BookRecommendation>> =
        localDataSource.observeAllBookRecommendations().map { entities -> entities.map { it.toDomain() } }

    override fun observeLibraryRecommendationCounts(): Flow<Map<Long, Int>> =
        localDataSource.observeLibraryRecommendationCounts().map { rows ->
            rows.associate { it.recommenderId to it.bookCount }
        }

    override fun observeForBook(bookId: Int): Flow<List<BookRecommendation>> =
        localDataSource.observeForBook(bookId = bookId).map { entities -> entities.map { it.toDomain() } }

    override fun observeForRecommender(id: Long): Flow<List<BookRecommendation>> =
        localDataSource.observeForRecommender(recommenderId = id).map { entities -> entities.map { it.toDomain() } }

    override suspend fun saveForBook(
        bookId: Int,
        picks: List<RecommendationPick>,
        unpickedPeople: List<NewRecommender>,
    ) {
        val existing = picks
            .mapNotNull { pick ->
                val person = pick.person as? PickedPerson.Existing ?: return@mapNotNull null

                BookRecommendationEntity(
                    bookId = bookId,
                    recommenderId = person.id,
                    note = pick.note.cleanedNote(),
                )
            }
            .distinctBy { it.recommenderId }

        val newPeople = picks.mapNotNull { pick ->
            val person = pick.person as? PickedPerson.New ?: return@mapNotNull null

            NewRecommenderLink(
                recommender = RecommenderEntity(
                    name = person.person.name.cleanedName(),
                    nameKey = recommenderNameKey(person.person.name),
                    note = person.person.note.cleanedNote(),
                ),
                note = pick.note.cleanedNote(),
            )
        }

        val unlinkedPeople = unpickedPeople.map { person ->
            RecommenderEntity(
                name = person.name.cleanedName(),
                nameKey = recommenderNameKey(person.name),
                note = person.note.cleanedNote(),
            )
        }

        val people = newPeople.map { it.recommender } + unlinkedPeople
        val seenKeys = mutableSetOf<String>()

        people.forEach { person ->
            val repeated = seenKeys.add(person.nameKey).not()

            if (repeated || localDataSource.isNameTaken(name = person.name)) {
                throw RecommenderNameTakenException(name = person.name)
            }
        }

        localDataSource.saveForBook(
            bookId = bookId,
            existing = existing,
            newPeople = newPeople,
            unlinkedPeople = unlinkedPeople,
        )
    }

    override suspend fun create(person: NewRecommender) {
        val name = person.name.cleanedName()

        if (localDataSource.isNameTaken(name = name)) throw RecommenderNameTakenException(name = name)

        localDataSource.insert(
            entity = RecommenderEntity(
                name = name,
                nameKey = recommenderNameKey(name),
                note = person.note.cleanedNote(),
            ),
        )
    }

    override suspend fun update(recommender: Recommender) {
        val entity = recommender.toEntity()

        val nameTaken = localDataSource.isNameTaken(
            name = entity.name,
            excludedId = entity.id,
        )

        if (nameTaken) throw RecommenderNameTakenException(name = entity.name)

        localDataSource.update(entity = entity)
    }

    override suspend fun delete(id: Long) {
        localDataSource.delete(id = id)
    }
}
