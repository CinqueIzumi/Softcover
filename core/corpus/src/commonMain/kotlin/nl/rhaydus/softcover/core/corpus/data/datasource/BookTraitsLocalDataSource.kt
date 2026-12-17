package nl.rhaydus.softcover.core.corpus.data.datasource

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.database.privaterecord.dao.PrivateBookTraitsDao
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookTraitsEntity

internal interface BookTraitsLocalDataSource {
    fun observe(
        userId: Int,
        bookId: Int,
    ): Flow<PrivateBookTraitsEntity?>

    fun observeAll(userId: Int): Flow<List<PrivateBookTraitsEntity>>

    suspend fun get(
        userId: Int,
        bookId: Int,
    ): PrivateBookTraitsEntity?

    suspend fun upsert(entity: PrivateBookTraitsEntity)

    suspend fun delete(
        userId: Int,
        bookId: Int,
    )
}

internal class BookTraitsLocalDataSourceImpl(
    private val dao: PrivateBookTraitsDao,
) : BookTraitsLocalDataSource {
    override fun observe(
        userId: Int,
        bookId: Int,
    ): Flow<PrivateBookTraitsEntity?> = dao.observe(
        userId = userId,
        bookId = bookId,
    )

    override fun observeAll(userId: Int): Flow<List<PrivateBookTraitsEntity>> = dao.observeAll(userId = userId)

    override suspend fun get(
        userId: Int,
        bookId: Int,
    ): PrivateBookTraitsEntity? = dao.get(
        userId = userId,
        bookId = bookId,
    )

    override suspend fun upsert(entity: PrivateBookTraitsEntity) = dao.upsert(entity = entity)

    override suspend fun delete(
        userId: Int,
        bookId: Int,
    ) = dao.delete(
        userId = userId,
        bookId = bookId,
    )
}
