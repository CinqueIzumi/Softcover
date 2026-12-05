package nl.rhaydus.softcover.feature.profile.presentation.state

internal data class AtlasContentsRowUiModel(
    val chapter: AtlasChapter,
    val number: String,
    val title: String,
    val finding: String,
    val mark: AtlasContentsMark,
    val isLoading: Boolean,
)
