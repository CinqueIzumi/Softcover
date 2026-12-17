package nl.rhaydus.softcover.core.corpus.data.repository

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.corpus.data.datasource.RecommendersLocalDataSource
import nl.rhaydus.softcover.core.corpus.data.mapper.cleanedName
import nl.rhaydus.softcover.core.corpus.data.mapper.cleanedNote
import nl.rhaydus.softcover.core.corpus.data.mapper.toDomain
import nl.rhaydus.softcover.core.corpus.data.mapper.toEntity
import nl.rhaydus.softcover.core.corpus.domain.exception.RecommenderNameTakenException
import nl.rhaydus.softcover.core.corpus.domain.repository.RecommendersRepository
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookRecommendationEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateNewRecommenderLink
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateRecommenderEntity
import nl.rhaydus.softcover.core.domain.model.BookRecommendation
import nl.rhaydus.softcover.core.domain.model.NewRecommender
import nl.rhaydus.softcover.core.domain.model.PickedPerson
import nl.rhaydus.softcover.core.domain.model.RecommendationPick
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.domain.model.recommenderNameKey
import nl.rhaydus.softcover.core.identity.domain.repository.UserIdentityRepository

internal class RecommendersRepositoryImpl(
    private val localDataSource: RecommendersLocalDataSource,
    private val userIdentityRepository: UserIdentityRepository,
) : RecommendersRepository {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeAll(): Flow<List<Recommender>> = userIdentityRepository
        .observeActiveUserId()
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(emptyList())
            } else {
                localDataSource.observeAll(userId = userId).map { entities ->
                    entities.map { it.toDomain() }
                }
            }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observe(id: Long): Flow<Recommender?> = userIdentityRepository
        .observeActiveUserId()
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(null)
            } else {
                localDataSource.observe(
                    userId = userId,
                    id = id,
                ).map { it?.toDomain() }
            }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeAllBookRecommendations(): Flow<List<BookRecommendation>> = userIdentityRepository
        .observeActiveUserId()
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(emptyList())
            } else {
                localDataSource.observeAllBookRecommendations(userId = userId).map { entities ->
                    entities.map { it.toDomain() }
                }
            }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeLibraryRecommendationCounts(): Flow<Map<Long, Int>> = userIdentityRepository
        .observeActiveUserId()
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(emptyMap())
            } else {
                localDataSource.observeLibraryRecommendationCounts(userId = userId)
            }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeForBook(bookId: Int): Flow<List<BookRecommendation>> = userIdentityRepository
        .observeActiveUserId()
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(emptyList())
            } else {
                localDataSource.observeForBook(
                    userId = userId,
                    bookId = bookId,
                ).map { entities -> entities.map { it.toDomain() } }
            }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeForRecommender(id: Long): Flow<List<BookRecommendation>> = userIdentityRepository
        .observeActiveUserId()
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(emptyList())
            } else {
                localDataSource.observeForRecommender(
                    userId = userId,
                    recommenderId = id,
                ).map { entities -> entities.map { it.toDomain() } }
            }
        }

    override suspend fun saveForBook(
        bookId: Int,
        picks: List<RecommendationPick>,
        unpickedPeople: List<NewRecommender>,
    ) {
        val userId = userIdentityRepository.requireActiveUserId()

        val existing = picks
            .mapNotNull { pick ->
                val person = pick.person as? PickedPerson.Existing ?: return@mapNotNull null

                PrivateBookRecommendationEntity(
                    userId = userId,
                    bookId = bookId,
                    recommenderId = person.id,
                    note = pick.note.cleanedNote(),
                )
            }
            .distinctBy { it.recommenderId }

        val newPeople = picks.mapNotNull { pick ->
            val person = pick.person as? PickedPerson.New ?: return@mapNotNull null

            PrivateNewRecommenderLink(
                recommender = PrivateRecommenderEntity(
                    userId = userId,
                    name = person.person.name.cleanedName(),
                    nameKey = recommenderNameKey(person.person.name),
                    note = person.person.note.cleanedNote(),
                ),
                note = pick.note.cleanedNote(),
            )
        }

        val unlinkedPeople = unpickedPeople.map { person ->
            PrivateRecommenderEntity(
                userId = userId,
                name = person.name.cleanedName(),
                nameKey = recommenderNameKey(person.name),
                note = person.note.cleanedNote(),
            )
        }

        val people = newPeople.map { it.recommender } + unlinkedPeople
        val seenKeys = mutableSetOf<String>()

        people.forEach { person ->
            val repeated = seenKeys.add(person.nameKey).not()

            val taken = localDataSource.isNameTaken(
                userId = userId,
                name = person.name,
            )

            if (repeated || taken) {
                throw RecommenderNameTakenException(name = person.name)
            }
        }

        localDataSource.saveForBook(
            userId = userId,
            bookId = bookId,
            existing = existing,
            newPeople = newPeople,
            unlinkedPeople = unlinkedPeople,
        )
    }

    override suspend fun create(person: NewRecommender) {
        val userId = userIdentityRepository.requireActiveUserId()
        val name = person.name.cleanedName()

        val taken = localDataSource.isNameTaken(
            userId = userId,
            name = name,
        )

        if (taken) throw RecommenderNameTakenException(name = name)

        localDataSource.insert(
            entity = PrivateRecommenderEntity(
                userId = userId,
                name = name,
                nameKey = recommenderNameKey(name),
                note = person.note.cleanedNote(),
            ),
        )
    }

    override suspend fun update(recommender: Recommender) {
        val userId = userIdentityRepository.requireActiveUserId()
        val entity = recommender.toEntity(userId = userId)

        val nameTaken = localDataSource.isNameTaken(
            userId = userId,
            name = entity.name,
            excludedId = entity.id,
        )

        if (nameTaken) throw RecommenderNameTakenException(name = entity.name)

        localDataSource.update(entity = entity)
    }

    override suspend fun delete(id: Long) {
        val userId = userIdentityRepository.requireActiveUserId()

        localDataSource.delete(
            userId = userId,
            id = id,
        )
    }
}
