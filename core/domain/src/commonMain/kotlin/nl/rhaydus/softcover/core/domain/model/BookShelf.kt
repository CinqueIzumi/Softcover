package nl.rhaydus.softcover.core.domain.model

sealed interface BookShelf {
    data class All(
        val statuses: Set<UserBookStatus>,
        val listIds: Set<Int>,
    ) : BookShelf

    data class Status(val status: UserBookStatus) : BookShelf
}
