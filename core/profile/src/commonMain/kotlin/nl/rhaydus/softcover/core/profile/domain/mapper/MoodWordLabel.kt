package nl.rhaydus.softcover.core.profile.domain.mapper

import nl.rhaydus.softcover.core.domain.model.MoodWord

internal fun MoodWord.label(): String = when (this) {
    is MoodWord.Preset -> mood.name
    is MoodWord.Own -> text
}
