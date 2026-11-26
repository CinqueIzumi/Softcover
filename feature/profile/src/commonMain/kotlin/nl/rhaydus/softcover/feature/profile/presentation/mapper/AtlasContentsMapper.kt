package nl.rhaydus.softcover.feature.profile.presentation.mapper

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasChapter
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasContentsRowUiModel

/** [chapters] are the ones the scope shows; the headline counts them. */
internal fun atlasContentsHeader(chapters: List<AtlasChapter> = AtlasChapter.entries): SectionHeaderUiModel {
    val count = chapters.size

    return SectionHeaderUiModel.Section(
        eyebrow = "In this atlas",
        headline = if (count == 1) "One chapter" else "$count chapters",
    )
}

internal fun atlasContentsRows(
    chapters: List<AtlasChapter> = AtlasChapter.entries,
): ImmutableList<AtlasContentsRowUiModel> =
    chapters
        .map { chapter ->
            AtlasContentsRowUiModel(
                chapter = chapter,
                number = chapter.number,
                title = chapter.title,
                caption = chapter.caption,
            )
        }
        .toImmutableList()

/** Numbered like [atlasContentsRows], so a chapter and its contents row agree. */
internal fun atlasChapterHeader(chapter: AtlasChapter): SectionHeaderUiModel =
    SectionHeaderUiModel.Section(eyebrow = atlasChapterEyebrow(chapter))

/** The "02 · Seasons and records" line a chapter's header opens with, so a header and its contents row agree. */
internal fun atlasChapterEyebrow(chapter: AtlasChapter): String = "${chapter.number} · ${chapter.title}"
