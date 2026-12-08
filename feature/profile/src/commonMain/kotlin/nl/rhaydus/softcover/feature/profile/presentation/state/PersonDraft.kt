package nl.rhaydus.softcover.feature.profile.presentation.state

import androidx.compose.runtime.Immutable

@Immutable
internal data class PersonDraft(
    val savedName: String,
    val name: String,
    val relation: String,
    val confirmingRemove: Boolean = false,
    val saving: Boolean = false,
    val opened: PersonDraft? = null,
) {
    val changed: Boolean
        get() = opened != null && copy(
            opened = null,
            confirmingRemove = opened.confirmingRemove,
            saving = opened.saving,
        ) != opened

    fun asOpened(): PersonDraft = copy(opened = this)
}
