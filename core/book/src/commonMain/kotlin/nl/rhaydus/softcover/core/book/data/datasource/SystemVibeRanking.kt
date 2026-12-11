package nl.rhaydus.softcover.core.book.data.datasource

import nl.rhaydus.softcover.core.domain.model.SystemVibeDetails

sealed interface SystemVibeRanking {
    data object Missing : SystemVibeRanking

    data class Generating(val details: SystemVibeDetails) : SystemVibeRanking

    data class Ready(
        val bookIds: List<Int>,
        val details: SystemVibeDetails,
    ) : SystemVibeRanking
}
