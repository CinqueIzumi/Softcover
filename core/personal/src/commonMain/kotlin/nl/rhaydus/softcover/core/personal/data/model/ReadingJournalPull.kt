package nl.rhaydus.softcover.core.personal.data.model

import nl.rhaydus.softcover.core.database.model.ProgressHistoryEntity

data class ReadingJournalPull(
    val entities: List<ProgressHistoryEntity>,
    val newestUpdatedAtEpochMillis: Long?,
)
