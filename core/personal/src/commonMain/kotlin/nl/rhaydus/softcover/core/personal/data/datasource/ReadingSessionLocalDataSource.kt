package nl.rhaydus.softcover.core.personal.data.datasource

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.database.privaterecord.dao.PrivateReadingSessionDao
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateReadingSessionEntity

interface ReadingSessionLocalDataSource {
    fun observeByBookId(
        userId: Int,
        bookId: Int,
    ): Flow<List<PrivateReadingSessionEntity>>

    fun observeAll(userId: Int): Flow<List<PrivateReadingSessionEntity>>

    fun observeActive(userId: Int): Flow<PrivateReadingSessionEntity?>

    fun observeById(
        userId: Int,
        id: Long,
    ): Flow<PrivateReadingSessionEntity?>

    suspend fun insert(entity: PrivateReadingSessionEntity): Long

    suspend fun update(entity: PrivateReadingSessionEntity)

    suspend fun delete(
        userId: Int,
        id: Long,
    )
}

internal class ReadingSessionLocalDataSourceImpl(
    private val dao: PrivateReadingSessionDao,
) : ReadingSessionLocalDataSource {
    override fun observeByBookId(
        userId: Int,
        bookId: Int,
    ): Flow<List<PrivateReadingSessionEntity>> = dao.observeByBookId(
        userId = userId,
        bookId = bookId,
    )

    override fun observeAll(userId: Int): Flow<List<PrivateReadingSessionEntity>> = dao.observeAll(userId = userId)

    override fun observeActive(userId: Int): Flow<PrivateReadingSessionEntity?> = dao.observeActive(userId = userId)

    override fun observeById(
        userId: Int,
        id: Long,
    ): Flow<PrivateReadingSessionEntity?> = dao.observeById(
        userId = userId,
        id = id,
    )

    override suspend fun insert(entity: PrivateReadingSessionEntity): Long = dao.insert(entity = entity)

    override suspend fun update(entity: PrivateReadingSessionEntity) = dao.update(entity = entity)

    override suspend fun delete(
        userId: Int,
        id: Long,
    ) = dao.deleteById(
        userId = userId,
        id = id,
    )
}
