package nl.rhaydus.softcover.core.corpus.data.datasource

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.database.privaterecord.dao.PrivateMoodMomentsDao
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateMoodMomentEntity

internal interface MoodMomentsLocalDataSource {
    fun observeAll(userId: Int): Flow<List<PrivateMoodMomentEntity>>

    fun observe(
        userId: Int,
        bookId: Int,
    ): Flow<List<PrivateMoodMomentEntity>>

    suspend fun insert(entity: PrivateMoodMomentEntity): Long

    suspend fun update(entity: PrivateMoodMomentEntity)

    suspend fun delete(
        userId: Int,
        id: Long,
    )
}

internal class MoodMomentsLocalDataSourceImpl(
    private val dao: PrivateMoodMomentsDao,
) : MoodMomentsLocalDataSource {
    override fun observeAll(userId: Int): Flow<List<PrivateMoodMomentEntity>> = dao.observeAll(userId = userId)

    override fun observe(
        userId: Int,
        bookId: Int,
    ): Flow<List<PrivateMoodMomentEntity>> = dao.observe(
        userId = userId,
        bookId = bookId,
    )

    override suspend fun insert(entity: PrivateMoodMomentEntity): Long = dao.insert(entity = entity)

    override suspend fun update(entity: PrivateMoodMomentEntity) = dao.update(entity = entity)

    override suspend fun delete(
        userId: Int,
        id: Long,
    ) = dao.delete(
        userId = userId,
        id = id,
    )
}
