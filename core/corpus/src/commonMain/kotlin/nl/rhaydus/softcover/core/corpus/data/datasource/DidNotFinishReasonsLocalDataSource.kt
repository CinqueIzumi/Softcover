package nl.rhaydus.softcover.core.corpus.data.datasource

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.database.privaterecord.dao.PrivateDidNotFinishReasonsDao
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateDidNotFinishReasonsEntity

internal interface DidNotFinishReasonsLocalDataSource {
    fun observeAll(userId: Int): Flow<List<PrivateDidNotFinishReasonsEntity>>

    fun observe(
        userId: Int,
        bookId: Int,
    ): Flow<PrivateDidNotFinishReasonsEntity?>

    suspend fun get(
        userId: Int,
        bookId: Int,
    ): PrivateDidNotFinishReasonsEntity?

    suspend fun upsert(entity: PrivateDidNotFinishReasonsEntity)

    suspend fun delete(
        userId: Int,
        bookId: Int,
    )
}

internal class DidNotFinishReasonsLocalDataSourceImpl(
    private val dao: PrivateDidNotFinishReasonsDao,
) : DidNotFinishReasonsLocalDataSource {
    override fun observeAll(userId: Int): Flow<List<PrivateDidNotFinishReasonsEntity>> =
        dao.observeAll(userId = userId)

    override fun observe(
        userId: Int,
        bookId: Int,
    ): Flow<PrivateDidNotFinishReasonsEntity?> = dao.observe(
        userId = userId,
        bookId = bookId,
    )

    override suspend fun get(
        userId: Int,
        bookId: Int,
    ): PrivateDidNotFinishReasonsEntity? = dao.get(
        userId = userId,
        bookId = bookId,
    )

    override suspend fun upsert(entity: PrivateDidNotFinishReasonsEntity) = dao.upsert(entity = entity)

    override suspend fun delete(
        userId: Int,
        bookId: Int,
    ) = dao.delete(
        userId = userId,
        bookId = bookId,
    )
}
