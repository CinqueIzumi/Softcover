package nl.rhaydus.softcover.core.component.field

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType

private val TextFieldUiModel.submits: Boolean
    get() = submittable || variant is TextFieldVariant.Numeral

private val TextFieldUiModel.keyboardType: KeyboardType
    get() = when (variant) {
        is TextFieldVariant.Numeral -> KeyboardType.Number
        is TextFieldVariant.Outlined -> when (variant.keyboard) {
            TextFieldKeyboard.Text -> KeyboardType.Text
            TextFieldKeyboard.Number -> KeyboardType.Number
            TextFieldKeyboard.Decimal -> KeyboardType.Decimal
        }
        is TextFieldVariant.Pill,
        is TextFieldVariant.Filled,
        TextFieldVariant.Multiline,
        TextFieldVariant.Hero,
        TextFieldVariant.Bare,
        TextFieldVariant.Plain -> KeyboardType.Text
    }

internal fun TextFieldUiModel.keyboardOptions(): KeyboardOptions = KeyboardOptions(
    keyboardType = keyboardType,
    imeAction = if (submits) ImeAction.Done else ImeAction.Default,
)

/** [onDone] runs before [TextFieldEvent.Submitted] is sent. */
internal fun TextFieldUiModel.keyboardActions(
    onEvent: (TextFieldEvent) -> Unit,
    onDone: () -> Unit = {},
): KeyboardActions = if (submits) {
    KeyboardActions(
        onDone = {
            onDone()
            onEvent(TextFieldEvent.Submitted(key = key))
        },
    )
} else {
    KeyboardActions.Default
}
