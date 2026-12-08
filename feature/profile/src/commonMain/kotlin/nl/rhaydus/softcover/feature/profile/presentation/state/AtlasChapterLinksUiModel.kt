package nl.rhaydus.softcover.feature.profile.presentation.state

import androidx.compose.runtime.Immutable

/** The neighbouring chapters; a null side means the chapter is first or last. */
@Immutable
internal data class AtlasChapterLinksUiModel(
    val previous: AtlasChapterLinkUiModel?,
    val next: AtlasChapterLinkUiModel?,
)
