package nl.rhaydus.softcover.feature.profile.presentation.state

import androidx.compose.runtime.Immutable

@Immutable
internal data class AtlasChapterLinkUiModel(
    val chapter: AtlasChapter,
    val eyebrow: String,
    val title: String,
)
