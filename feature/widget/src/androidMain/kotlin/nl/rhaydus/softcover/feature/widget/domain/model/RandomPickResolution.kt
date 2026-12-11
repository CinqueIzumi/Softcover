package nl.rhaydus.softcover.feature.widget.domain.model

internal sealed interface RandomPickResolution {
    /** [bookId] is `null` when the source resolved but holds no unread book. */
    data class Resolved(
        val bookId: Int?,
        val source: RandomPickSource,
    ) : RandomPickResolution

    /** The configured list is no longer stored on the device, so there is nothing to pick from. */
    data object SourceUnavailable : RandomPickResolution
}
