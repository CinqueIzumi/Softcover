package nl.rhaydus.softcover.core.component.field

import androidx.compose.runtime.Immutable
import nl.rhaydus.softcover.core.component.button.PillButtonUiModel
import nl.rhaydus.softcover.core.designsystem.presentation.icon.SoftcoverIcon

@Immutable
sealed interface TextFieldVariant {
    /**
     * A tonal, fully-rounded single line. [trailing] fades and scales in and out as it comes and goes.
     * A [TextFieldPillSize.Compact] pill sits on a lighter tone than the others.
     */
    data class Pill(
        val leadingIcon: SoftcoverIcon? = null,
        val trailing: PillButtonUiModel? = null,
        val size: TextFieldPillSize = TextFieldPillSize.Regular,
    ) : TextFieldVariant

    /**
     * A tall filled field for sheet forms; its fill deepens while focused. A [multiline] field top-aligns,
     * grows with its text and takes Return as a new line.
     */
    data class Filled(
        val leadingIcon: SoftcoverIcon? = null,
        val multiline: Boolean = false,
    ) : TextFieldVariant

    /** A non-null [label] floats above the value. */
    data class Outlined(
        val label: String? = null,
        val keyboard: TextFieldKeyboard = TextFieldKeyboard.Text,
    ) : TextFieldVariant

    /** An outlined box at least four lines tall that grows with its text. Return adds a line, so it never submits. */
    data object Multiline : TextFieldVariant

    /** Borderless display-face text, centred and shrunk until a long value fits one line. */
    data object Hero : TextFieldVariant

    /** Borderless, start-aligned italic title-face text, so the field reads as an editorial-face sheet row. */
    data object Bare : TextFieldVariant

    /** [Bare] in the upright body face, so the field reads as a body-face sheet row. */
    data object Plain : TextFieldVariant

    /**
     * A centred numeric entry sized for [charCount] glyphs. Input is limited to digits and its text is
     * selected when it gains focus. It always uses the number keyboard, and Done dismisses focus and
     * always submits, whatever [TextFieldUiModel.submittable] says. Its placeholder shows while empty.
     */
    data class Numeral(val charCount: Int) : TextFieldVariant
}
