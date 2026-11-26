package nl.rhaydus.softcover.core.profile.domain.mapper

import nl.rhaydus.softcover.core.domain.model.BookMood
import nl.rhaydus.softcover.core.domain.model.Mood
import nl.rhaydus.softcover.core.domain.model.MoodWord

internal fun List<List<BookMood>>.normaliseMoodWords(): List<List<BookMood>> {
    val presetsByName = Mood.entries.associateBy { it.name.lowercase() }

    val spellings = flatten()
        .mapNotNull { (it.word as? MoodWord.Own)?.text?.trim() }
        .filter { presetsByName[it.lowercase()] == null }
        .groupingBy { it }
        .eachCount()

    val ownSpelling = spellings.keys
        .groupBy { it.lowercase() }
        .mapValues { (_, variants) ->
            variants.sortedWith(compareByDescending<String> { spellings.getValue(it) }.thenBy { it }).first()
        }

    fun MoodWord.normalised(): MoodWord = when (this) {
        is MoodWord.Preset -> this

        is MoodWord.Own -> {
            val key = text.trim().lowercase()
            presetsByName[key]?.let { MoodWord.Preset(it) } ?: MoodWord.Own(ownSpelling.getValue(key))
        }
    }

    return map { bookMoods -> bookMoods.map { it.copy(word = it.word.normalised()) } }
}
