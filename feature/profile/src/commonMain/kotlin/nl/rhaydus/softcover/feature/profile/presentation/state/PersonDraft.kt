package nl.rhaydus.softcover.feature.profile.presentation.state

internal data class PersonDraft(
    val savedName: String,
    val name: String,
    val relation: String,
    val confirmingRemove: Boolean = false,
    val saving: Boolean = false,
)
