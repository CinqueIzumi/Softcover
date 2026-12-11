package nl.rhaydus.softcover.core.domain.model

import kotlinx.datetime.LocalDate

internal fun List<UserBookRead>.newestFinishedOrNull(): UserBookRead? = this
    .filter { it.isFinished }
    .maxWithOrNull(
        compareBy<UserBookRead> { it.finishedAt }
            .thenBy { it.isPlaceholder }
            .thenBy { it.id },
    )

internal fun List<UserBookRead>.newestFirst(): List<UserBookRead> = sortedWith(
    compareByDescending<UserBookRead> { it.isPlaceholder }
        .thenByDescending { it.id },
)

internal fun finishDateOf(
    reads: List<UserBookRead>,
    lastReadDate: String?,
): LocalDate? = listOfNotNull(
    reads.newestFinishedOrNull()?.finishedAt?.toLocalDateOrNull(),
    lastReadDate?.toLocalDateOrNull(),
).maxOrNull()

internal fun String.toLocalDateOrNull(): LocalDate? = runCatching { LocalDate.parse(this) }.getOrNull()
