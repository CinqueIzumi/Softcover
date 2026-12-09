package nl.rhaydus.softcover.core.profile.domain.model

import kotlinx.datetime.LocalDate

data class WaitingSince(
    val bookId: Int,
    val since: LocalDate,
)
