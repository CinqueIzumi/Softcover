package nl.rhaydus.softcover.feature.widget.domain.model

import nl.rhaydus.softcover.core.domain.model.BookListSummary
import nl.rhaydus.softcover.core.domain.model.PoolSummary

internal data class RandomPickCandidates(
    val lists: List<BookListSummary>,
    val wantToRead: PoolSummary,
    val unreadOnLists: Map<Int, PoolSummary>,
)
