package nl.rhaydus.softcover.core.connectivity.data.store

import nl.rhaydus.common.AppLog
import nl.rhaydus.offlinesync.PendingWrite
import nl.rhaydus.offlinesync.PendingWriteStore
import nl.rhaydus.softcover.core.book.data.datasource.ProgressHistoryLocalDataSource
import nl.rhaydus.softcover.core.connectivity.data.mapper.toEntity
import nl.rhaydus.softcover.core.connectivity.data.mapper.toPendingUserBookWrite
import nl.rhaydus.softcover.core.database.dao.PendingUserBookWriteDao
import nl.rhaydus.softcover.core.domain.connectivity.PendingUserBookWrite
import nl.rhaydus.softcover.core.domain.connectivity.PendingUserBookWriteKind
import nl.rhaydus.softcover.core.domain.connectivity.USER_BOOK_WRITE_MAX_ATTEMPTS
import nl.rhaydus.softcover.core.domain.connectivity.UserBookWriteQueue

/**
 * Backs the foundation drainer's persistence seam with Room. Also *is* the enqueue side
 * ([UserBookWriteQueue]) — `PendingWriteStore<P>` extends `WriteQueue<P>`, so one type owns the table.
 *
 * The unique `(userBookId, kind)` index plus `insertReplacing` is what coalesces repeated writes of the
 * same kind for the same book into one queued row. A superseded progress write never reaches the server, so
 * its history row is deleted to keep local history mirroring the server.
 */
internal class PendingUserBookWriteStore(
    private val dao: PendingUserBookWriteDao,
    private val progressHistoryLocalDataSource: ProgressHistoryLocalDataSource,
) : PendingWriteStore<PendingUserBookWrite>, UserBookWriteQueue {
    override suspend fun enqueue(payload: PendingUserBookWrite) {
        append(write = payload)
    }

    override suspend fun append(write: PendingUserBookWrite): Long {
        val payload: PendingUserBookWrite = write

        if (payload.kind == PendingUserBookWriteKind.UPDATE_PROGRESS) {
            dao.getByUserBookIdAndKind(
                userBookId = payload.userBookId,
                kind = payload.kind.name,
            )?.progressHistoryId?.let { progressHistoryLocalDataSource.delete(localId = it) }
        }

        return dao.insertReplacing(entity = payload.toEntity())
    }

    override suspend fun remove(localId: Long) {
        dao.delete(localId = localId)
    }

    override suspend fun isCurrent(write: PendingUserBookWrite): Boolean {
        val stored: PendingUserBookWrite? = dao.getByUserBookIdAndKind(
            userBookId = write.userBookId,
            kind = write.kind.name,
        )?.toPendingUserBookWrite()

        return stored == write
    }

    override suspend fun pendingKindsByUserBook(): Map<Int, Set<PendingUserBookWriteKind>> =
        dao.getPending(maxAttempts = USER_BOOK_WRITE_MAX_ATTEMPTS)
            .mapNotNull { it.toPendingUserBookWrite() }
            .groupBy(
                { it.userBookId },
                { it.kind },
            )
            .mapValues { (_, kinds) -> kinds.toSet() }

    override suspend fun hasOlderPending(
        bookId: Int,
        exceptLocalId: Long,
    ): Boolean = dao.hasOlderPending(
        bookId = bookId,
        exceptLocalId = exceptLocalId,
        maxAttempts = USER_BOOK_WRITE_MAX_ATTEMPTS,
    )

    override suspend fun hasPending(): Boolean =
        dao.getPending(maxAttempts = USER_BOOK_WRITE_MAX_ATTEMPTS).isNotEmpty()

    override suspend fun getPending(): List<PendingWrite<PendingUserBookWrite>> = dao.getPending().mapNotNull { entity ->
        val payload: PendingUserBookWrite? = entity.toPendingUserBookWrite()

        if (payload == null) {
            // A row whose kind we cannot parse can never be replayed, so retrying it forever only
            // keeps it in the table. Drop it rather than let it accumulate behind the poison cap.
            AppLog.e("Discarding unreplayable pending user-book write: unknown kind '${entity.kind}'")

            dao.delete(localId = entity.localId)

            return@mapNotNull null
        }

        PendingWrite(
            localId = entity.localId,
            attempts = entity.attempts,
            payload = payload,
        )
    }

    suspend fun count(): Int = dao.count()

    override suspend fun delete(localId: Long) {
        dao.delete(localId = localId)
    }

    override suspend fun incrementAttempts(localId: Long) {
        dao.incrementAttempts(localId = localId)
    }

    override suspend fun abandon(write: PendingWrite<PendingUserBookWrite>) {
        write.payload.progressHistoryId?.let { progressHistoryLocalDataSource.delete(localId = it) }

        dao.delete(localId = write.localId)
    }
}
