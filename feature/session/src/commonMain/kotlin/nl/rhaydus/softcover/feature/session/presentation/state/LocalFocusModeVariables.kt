package nl.rhaydus.softcover.feature.session.presentation.state

import nl.rhaydus.toad.LocalVariables

/**
 * @property isFirstFocusEvent True from a focus reset until the first text callback after focus returns,
 * which carries only the selection the field restored and must not be read as typing.
 * @property finishQuestionBookId The book the open finish question asks about, so the answer cannot land on a
 * book that became active while the question was open.
 */
internal data class LocalFocusModeVariables(
    val isFirstFocusEvent: Boolean = true,
    val finishQuestionBookId: Int? = null,
) : LocalVariables
