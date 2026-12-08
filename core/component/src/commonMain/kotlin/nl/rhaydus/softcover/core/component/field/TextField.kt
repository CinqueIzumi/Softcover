package nl.rhaydus.softcover.core.component.field

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import nl.rhaydus.designsystem.modifier.rememberShakeTrigger
import nl.rhaydus.designsystem.modifier.shakeOnError
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.text.SoftcoverText
import nl.rhaydus.softcover.core.designsystem.presentation.theme.editorialTypography

@Composable
fun TextField(
    model: TextFieldUiModel,
    onEvent: (TextFieldEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    TextFieldBody(
        model = model,
        onEvent = onEvent,
        ink = MaterialTheme.colorScheme.onSurface,
        modifier = modifier,
    )
}

@Composable
internal fun TextFieldBody(
    model: TextFieldUiModel,
    onEvent: (TextFieldEvent) -> Unit,
    ink: Color,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester = remember { FocusRequester() },
) {
    val centred = model.variant is TextFieldVariant.Hero || model.variant is TextFieldVariant.Numeral

    val shake = rememberShakeTrigger()

    LaunchedEffect(model.error?.shaking) {
        if (model.error?.shaking == true) shake.shake()
    }

    LaunchedEffect(model.autoFocus) {
        if (model.autoFocus) focusRequester.requestFocus()
    }

    Column(
        horizontalAlignment = if (centred) Alignment.CenterHorizontally else Alignment.Start,
        modifier = modifier
            .shakeOnError(
                trigger = shake,
                onShakeEnd = { onEvent(TextFieldEvent.ShakeEnded(key = model.key)) },
            )
            .semantics { model.error?.let { error(it.message) } },
    ) {
        when (val variant = model.variant) {
            is TextFieldVariant.Pill -> PillTextField(
                model = model,
                variant = variant,
                onEvent = onEvent,
                focusRequester = focusRequester,
            )

            is TextFieldVariant.Filled -> FilledTextField(
                model = model,
                variant = variant,
                onEvent = onEvent,
                focusRequester = focusRequester,
            )

            is TextFieldVariant.Outlined -> OutlinedTextFieldBody(
                model = model,
                variant = variant,
                onEvent = onEvent,
                focusRequester = focusRequester,
            )

            is TextFieldVariant.Multiline -> MultilineTextFieldBody(
                model = model,
                onEvent = onEvent,
                focusRequester = focusRequester,
            )

            is TextFieldVariant.Hero -> HeroTextField(
                model = model,
                onEvent = onEvent,
                focusRequester = focusRequester,
            )

            is TextFieldVariant.Bare -> BareTextField(
                model = model,
                style = MaterialTheme.editorialTypography.titleLarge.copy(fontStyle = FontStyle.Italic),
                onEvent = onEvent,
                focusRequester = focusRequester,
                ink = ink,
            )

            is TextFieldVariant.Plain -> BareTextField(
                model = model,
                style = MaterialTheme.typography.bodyLarge,
                onEvent = onEvent,
                focusRequester = focusRequester,
                ink = ink,
            )

            is TextFieldVariant.Numeral -> NumeralTextField(
                model = model,
                variant = variant,
                onEvent = onEvent,
                focusRequester = focusRequester,
            )
        }

        val motionScheme = MaterialTheme.motionScheme

        AnimatedContent(
            targetState = model.error?.message,
            transitionSpec = {
                fadeIn(animationSpec = motionScheme.defaultEffectsSpec())
                    .togetherWith(fadeOut(animationSpec = motionScheme.defaultEffectsSpec()))
                    .using(SizeTransform { _, _ -> motionScheme.defaultSpatialSpec() })
            },
        ) { message ->
            if (message != null) {
                TextFieldErrorLine(
                    message = message,
                    centred = centred,
                )
            }
        }
    }
}

@Composable
private fun TextFieldErrorLine(
    message: String,
    centred: Boolean,
) {
    SoftcoverText(
        text = message,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
        textAlign = if (centred) TextAlign.Center else TextAlign.Start,
        modifier = Modifier
            .padding(top = Spacing.xs)
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}
