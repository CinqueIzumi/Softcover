package nl.rhaydus.softcover.core.personal.domain.usecase

import nl.rhaydus.common.runCatchingLogged
import nl.rhaydus.softcover.core.domain.model.JournalSyncMode
import nl.rhaydus.softcover.core.personal.domain.repository.ReadingJournalHistoryRepository

class SyncReadingJournalUseCase(
    private val repository: ReadingJournalHistoryRepository,
) {
    suspend operator fun invoke(mode: JournalSyncMode): Result<Unit> = runCatchingLogged {
        repository.syncReadingJournal(mode = mode)
    }
}
