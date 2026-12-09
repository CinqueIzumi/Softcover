package nl.rhaydus.softcover.core.corpus.data.datasource

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.database.dao.RecommendersDao
import nl.rhaydus.softcover.core.database.model.BookRecommendationEntity
import nl.rhaydus.softcover.core.database.model.NewRecommenderLink
import nl.rhaydus.softcover.core.database.model.RecommenderCountRow
import nl.rhaydus.softcover.core.database.model.RecommenderEntity
import nl.rhaydus.softcover.core.domain.model.recommenderNameKey

internal interface RecommendersLocalDataSource {
    fun observeAll(): Flow<List<RecommenderEntity>>

    fun observe(id: Long): Flow<RecommenderEntity?>

    fun observeAllBookRecommendations(): Flow<List<BookRecommendationEntity>>

    fun observeLibraryRecommendationCounts(): Flow<List<RecommenderCountRow>>

    fun observeForBook(bookId: Int): Flow<List<BookRecommendationEntity>>

    fun observeForRecommender(recommenderId: Long): Flow<List<BookRecommendationEntity>>

    suspend fun saveForBook(
        bookId: Int,
        existing: List<BookRecommendationEntity>,
        newPeople: List<NewRecommenderLink>,
        unlinkedPeople: List<RecommenderEntity>,
    )

    suspend fun isNameTaken(
        name: String,
        excludedId: Long = 0,
    ): Boolean

    suspend fun insert(entity: RecommenderEntity)

    suspend fun update(entity: RecommenderEntity)

    suspend fun delete(id: Long)
}

internal class RecommendersLocalDataSourceImpl(
    private val dao: RecommendersDao,
) : RecommendersLocalDataSource {
    override fun observeAll(): Flow<List<RecommenderEntity>> = dao.observeAll()

    override fun observe(id: Long): Flow<RecommenderEntity?> = dao.observe(id = id)

    override fun observeAllBookRecommendations(): Flow<List<BookRecommendationEntity>> =
        dao.observeAllBookRecommendations()

    override fun observeLibraryRecommendationCounts(): Flow<List<RecommenderCountRow>> =
        dao.observeLibraryRecommendationCounts()

    override fun observeForBook(bookId: Int): Flow<List<BookRecommendationEntity>> = dao.observeForBook(bookId = bookId)

    override fun observeForRecommender(recommenderId: Long): Flow<List<BookRecommendationEntity>> =
        dao.observeForRecommender(recommenderId = recommenderId)

    override suspend fun saveForBook(
        bookId: Int,
        existing: List<BookRecommendationEntity>,
        newPeople: List<NewRecommenderLink>,
        unlinkedPeople: List<RecommenderEntity>,
    ) = dao.saveForBook(
        bookId = bookId,
        existing = existing,
        newPeople = newPeople,
        unlinkedPeople = unlinkedPeople,
    )

    override suspend fun isNameTaken(
        name: String,
        excludedId: Long,
    ): Boolean = dao.isNameTaken(
        nameKey = recommenderNameKey(name),
        excludedId = excludedId,
    )

    override suspend fun insert(entity: RecommenderEntity) {
        dao.insert(entity = entity)
    }

    override suspend fun update(entity: RecommenderEntity) = dao.update(entity = entity)

    override suspend fun delete(id: Long) = dao.delete(id = id)
}
