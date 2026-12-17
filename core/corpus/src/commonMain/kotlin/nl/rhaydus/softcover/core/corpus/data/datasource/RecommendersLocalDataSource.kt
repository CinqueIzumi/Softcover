package nl.rhaydus.softcover.core.corpus.data.datasource

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.database.dao.BookDao
import nl.rhaydus.softcover.core.database.privaterecord.dao.PrivateRecommendersDao
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookRecommendationEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateNewRecommenderLink
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateRecommenderEntity
import nl.rhaydus.softcover.core.domain.model.recommenderNameKey

internal interface RecommendersLocalDataSource {
    fun observeAll(userId: Int): Flow<List<PrivateRecommenderEntity>>

    fun observe(
        userId: Int,
        id: Long,
    ): Flow<PrivateRecommenderEntity?>

    fun observeAllBookRecommendations(userId: Int): Flow<List<PrivateBookRecommendationEntity>>

    fun observeLibraryRecommendationCounts(userId: Int): Flow<Map<Long, Int>>

    fun observeForBook(
        userId: Int,
        bookId: Int,
    ): Flow<List<PrivateBookRecommendationEntity>>

    fun observeForRecommender(
        userId: Int,
        recommenderId: Long,
    ): Flow<List<PrivateBookRecommendationEntity>>

    suspend fun saveForBook(
        userId: Int,
        bookId: Int,
        existing: List<PrivateBookRecommendationEntity>,
        newPeople: List<PrivateNewRecommenderLink>,
        unlinkedPeople: List<PrivateRecommenderEntity>,
    )

    suspend fun isNameTaken(
        userId: Int,
        name: String,
        excludedId: Long = 0,
    ): Boolean

    suspend fun insert(entity: PrivateRecommenderEntity)

    suspend fun update(entity: PrivateRecommenderEntity)

    suspend fun delete(
        userId: Int,
        id: Long,
    )
}

internal class RecommendersLocalDataSourceImpl(
    private val dao: PrivateRecommendersDao,
    private val bookDao: BookDao,
) : RecommendersLocalDataSource {
    override fun observeAll(userId: Int): Flow<List<PrivateRecommenderEntity>> = dao.observeAll(userId = userId)

    override fun observe(
        userId: Int,
        id: Long,
    ): Flow<PrivateRecommenderEntity?> = dao.observe(
        userId = userId,
        id = id,
    )

    override fun observeAllBookRecommendations(userId: Int): Flow<List<PrivateBookRecommendationEntity>> =
        dao.observeAllBookRecommendations(userId = userId)

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeLibraryRecommendationCounts(userId: Int): Flow<Map<Long, Int>> = dao
        .observeAllBookRecommendations(userId = userId)
        .flatMapLatest { recommendations ->
            val bookIds = recommendations.map { it.bookId }.distinct()

            if (bookIds.isEmpty()) {
                flowOf(emptyMap())
            } else {
                bookDao.observeLibraryBookIdsAmong(bookIds = bookIds).map { libraryBookIds ->
                    val inLibrary = libraryBookIds.toHashSet()

                    recommendations
                        .asSequence()
                        .filter { it.bookId in inLibrary }
                        .groupingBy { it.recommenderId }
                        .eachCount()
                }
            }
        }
        .distinctUntilChanged()

    override fun observeForBook(
        userId: Int,
        bookId: Int,
    ): Flow<List<PrivateBookRecommendationEntity>> = dao.observeForBook(
        userId = userId,
        bookId = bookId,
    )

    override fun observeForRecommender(
        userId: Int,
        recommenderId: Long,
    ): Flow<List<PrivateBookRecommendationEntity>> = dao.observeForRecommender(
        userId = userId,
        recommenderId = recommenderId,
    )

    override suspend fun saveForBook(
        userId: Int,
        bookId: Int,
        existing: List<PrivateBookRecommendationEntity>,
        newPeople: List<PrivateNewRecommenderLink>,
        unlinkedPeople: List<PrivateRecommenderEntity>,
    ) = dao.saveForBook(
        userId = userId,
        bookId = bookId,
        existing = existing,
        newPeople = newPeople,
        unlinkedPeople = unlinkedPeople,
    )

    override suspend fun isNameTaken(
        userId: Int,
        name: String,
        excludedId: Long,
    ): Boolean = dao.isNameTaken(
        userId = userId,
        nameKey = recommenderNameKey(name),
        excludedId = excludedId,
    )

    override suspend fun insert(entity: PrivateRecommenderEntity) {
        dao.insert(entity = entity)
    }

    override suspend fun update(entity: PrivateRecommenderEntity) = dao.update(entity = entity)

    override suspend fun delete(
        userId: Int,
        id: Long,
    ) = dao.delete(
        userId = userId,
        id = id,
    )
}
