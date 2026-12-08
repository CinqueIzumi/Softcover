package nl.rhaydus.softcover.core.domain.account

import nl.rhaydus.softcover.core.domain.model.JournalSyncMode
import nl.rhaydus.softcover.core.domain.model.RefreshScope

interface RefreshLibraryUseCase {
    suspend operator fun invoke(
        scope: RefreshScope = RefreshScope.All,
        journalSyncMode: JournalSyncMode = JournalSyncMode.Auto,
    ): Result<Unit>
}
