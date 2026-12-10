package nl.rhaydus.softcover.core.book.data.datasource

sealed interface SystemVibeRanking {
    data object Missing : SystemVibeRanking

    data object Generating : SystemVibeRanking

    data class Ready(val bookIds: List<Int>) : SystemVibeRanking
}
