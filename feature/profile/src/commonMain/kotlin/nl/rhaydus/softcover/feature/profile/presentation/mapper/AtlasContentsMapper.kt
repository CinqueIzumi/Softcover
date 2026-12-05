package nl.rhaydus.softcover.feature.profile.presentation.mapper

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasChapter
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasChapterLinkUiModel
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasChapterLinksUiModel
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasContentsMark
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasContentsRowUiModel

private const val LOADING_FINDING = "A finding on its way"

internal fun atlasContentsHeader(): SectionHeaderUiModel = SectionHeaderUiModel.Section(
    eyebrow = "In this atlas",
    headline = "Eight chapters",
)

internal fun atlasContentsRows(): ImmutableList<AtlasContentsRowUiModel> =
    AtlasChapter.entries
        .map { chapter ->
            AtlasContentsRowUiModel(
                chapter = chapter,
                number = chapter.number,
                title = chapter.title,
                finding = LOADING_FINDING,
                mark = AtlasContentsMark.None,
                isLoading = true,
            )
        }
        .toImmutableList()

internal fun ImmutableList<AtlasContentsRowUiModel>.updating(
    chapter: AtlasChapter,
    transform: (AtlasContentsRowUiModel) -> AtlasContentsRowUiModel,
): ImmutableList<AtlasContentsRowUiModel> =
    map { row -> if (row.chapter == chapter) transform(row) else row }.toImmutableList()

internal fun ImmutableList<AtlasContentsRowUiModel>.withFinding(
    chapter: AtlasChapter,
    finding: String,
    mark: AtlasContentsMark,
): ImmutableList<AtlasContentsRowUiModel> = updating(chapter) {
    it.copy(
        finding = finding,
        mark = mark,
        isLoading = false,
    )
}

/** The "02 · Seasons and records" line a chapter's header opens with, so a header and its contents row agree. */
internal fun atlasChapterEyebrow(chapter: AtlasChapter): String = "${chapter.number} · ${chapter.title}"

internal fun atlasChapterLinks(): ImmutableMap<AtlasChapter, AtlasChapterLinksUiModel> =
    AtlasChapter.entries
        .associateWith { chapter ->
            AtlasChapterLinksUiModel(
                previous = AtlasChapter.entries.getOrNull(chapter.ordinal - 1)?.let {
                    chapterLink(
                        chapter = it,
                        direction = "Previous",
                    )
                },
                next = AtlasChapter.entries.getOrNull(chapter.ordinal + 1)?.let {
                    chapterLink(
                        chapter = it,
                        direction = "Next",
                    )
                },
            )
        }
        .toImmutableMap()

private fun chapterLink(
    chapter: AtlasChapter,
    direction: String,
) = AtlasChapterLinkUiModel(
    chapter = chapter,
    eyebrow = "$direction · ${chapter.number}",
    title = chapter.title,
)
