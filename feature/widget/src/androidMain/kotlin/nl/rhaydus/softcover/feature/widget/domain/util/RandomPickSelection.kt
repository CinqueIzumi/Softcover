package nl.rhaydus.softcover.feature.widget.domain.util

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.core.lists.domain.repository.ListsRepository
import nl.rhaydus.softcover.feature.widget.domain.model.RandomPickCadence
import nl.rhaydus.softcover.feature.widget.domain.model.RandomPickCandidates
import nl.rhaydus.softcover.feature.widget.domain.model.RandomPickPool
import nl.rhaydus.softcover.feature.widget.domain.model.RandomPickSettings
import nl.rhaydus.softcover.feature.widget.domain.model.RandomPickSource
import nl.rhaydus.softcover.feature.widget.domain.model.RandomPickState
import kotlin.random.Random
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

private val WEEKLY_PICK_LIFETIME = 7.days

internal val UNREAD_STATUSES: Set<BookStatus> = setOf(
    BookStatus.WantToRead,
    BookStatus.None,
)

internal fun RandomPickCandidates.poolFor(
    source: RandomPickSource,
    booksRepository: BooksRepository,
    listsRepository: ListsRepository,
): RandomPickPool? {
    fun listPool(listId: Int): RandomPickPool = ListPool(
        listId = listId,
        size = unreadOnLists[listId]?.size ?: 0,
        listsRepository = listsRepository,
    )

    return when (source) {
        RandomPickSource.WantToRead -> WantToReadPool(
            size = wantToRead.size,
            booksRepository = booksRepository,
        )

        RandomPickSource.Owned -> lists.firstOrNull { it.isOwned }?.let { listPool(listId = it.id) }

        is RandomPickSource.UserList -> lists.firstOrNull { it.id == source.listId }?.let { listPool(listId = it.id) }
    }
}

internal suspend fun resolvePick(
    state: RandomPickState,
    cadence: RandomPickCadence,
    pool: RandomPickPool,
    now: Instant,
    timeZone: TimeZone,
    random: Random,
): RandomPickState {
    val pickedBookId = state.pickedBookId

    val stillValid = pickedBookId != null &&
        isFresh(
            state = state,
            cadence = cadence,
            now = now,
            timeZone = timeZone,
        ) &&
        pool.contains(bookId = pickedBookId)

    return if (stillValid) {
        state
    } else {
        shufflePick(
            state = state,
            pool = pool,
            now = now,
            random = random,
        )
    }
}

internal suspend fun shufflePick(
    state: RandomPickState,
    pool: RandomPickPool,
    now: Instant,
    random: Random,
): RandomPickState {
    val excludedBookId = state.pickedBookId?.takeIf { pool.size > 1 && pool.contains(bookId = it) }
    val choices = if (excludedBookId == null) pool.size else pool.size - 1

    if (choices <= 0) return RandomPickState()

    val picked = pool.bookIdAt(
        offset = random.nextInt(choices),
        excludedBookId = excludedBookId,
    ) ?: return RandomPickState()

    return RandomPickState(
        pickedBookId = picked,
        pickedAtMillis = now.toEpochMilliseconds(),
    )
}

private fun isFresh(
    state: RandomPickState,
    cadence: RandomPickCadence,
    now: Instant,
    timeZone: TimeZone,
): Boolean {
    val pickedAt = state.pickedAtMillis?.let { Instant.fromEpochMilliseconds(it) } ?: return false

    return when (cadence) {
        RandomPickCadence.Daily -> pickedAt.toLocalDateTime(timeZone).date == now.toLocalDateTime(timeZone).date
        RandomPickCadence.Weekly -> now - pickedAt < WEEKLY_PICK_LIFETIME
        RandomPickCadence.OnShuffleOnly -> true
    }
}

internal fun weeklyPickExpiry(
    settings: RandomPickSettings,
    state: RandomPickState,
): Instant? {
    if (settings.cadence != RandomPickCadence.Weekly) return null

    val pickedAt = state.pickedAtMillis?.let { Instant.fromEpochMilliseconds(it) } ?: return null

    return pickedAt + WEEKLY_PICK_LIFETIME
}
