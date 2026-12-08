package nl.rhaydus.softcover.core.component.progress

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import nl.rhaydus.designsystem.modifier.skeletonMask
import nl.rhaydus.designsystem.theme.Corners
import nl.rhaydus.designsystem.theme.motion
import nl.rhaydus.softcover.core.designsystem.presentation.theme.LocalPositiveColor
import kotlin.math.abs
import kotlin.math.min

/**
 * A determinate progress bar. A [fraction] outside 0..1 is clamped when drawn.
 * While [isLoading] the bar is masked, and lifting the mask snaps to [fraction] instead of springing from
 * the stand-in value.
 *
 * [expectedFraction] is where the reader should be by now, clamped like [fraction]; null draws no pace stretch.
 * The stretch between the two is coloured as error when behind and as the positive colour when ahead, and
 * is omitted while loading or when the two differ by less than half a percent.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ProgressBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    expectedFraction: Float? = null,
) {
    val valueChange = MaterialTheme.motion.valueChange
    val behindColor = MaterialTheme.colorScheme.error
    val aheadColor = LocalPositiveColor.current

    val target = fraction.coerceIn(
        minimumValue = 0f,
        maximumValue = 1f,
    )

    val expectedTarget = expectedFraction?.coerceIn(
        minimumValue = 0f,
        maximumValue = 1f,
    )

    val animatedFraction = remember { Animatable(initialValue = target) }
    val animatedExpected = remember { Animatable(initialValue = expectedTarget ?: target) }
    var wasLoading by remember { mutableStateOf(isLoading) }
    var hadExpected by remember { mutableStateOf(expectedTarget != null) }

    val showsSegment = isLoading.not() && showsPaceSegment(
        fraction = target,
        expectedFraction = expectedTarget,
    )

    val segmentAlpha = animateFloatAsState(
        targetValue = if (showsSegment) 1f else 0f,
        animationSpec = valueChange,
    )

    LaunchedEffect(expectedTarget) {
        val moving = hadExpected
        hadExpected = expectedTarget != null

        if (expectedTarget == null) return@LaunchedEffect

        if (moving) {
            animatedExpected.animateTo(
                targetValue = expectedTarget,
                animationSpec = valueChange,
            )
        } else {
            animatedExpected.snapTo(expectedTarget)
        }
    }

    LaunchedEffect(target, isLoading) {
        val revealing = wasLoading
        wasLoading = isLoading

        if (isLoading.not() && revealing.not()) {
            animatedFraction.animateTo(
                targetValue = target,
                animationSpec = valueChange,
            )
        } else {
            animatedFraction.snapTo(target)
        }
    }

    LinearWavyProgressIndicator(
        progress = { animatedFraction.value },
        modifier = modifier
            .fillMaxWidth()
            .height(height = 12.dp)
            .skeletonMask(
                visible = isLoading,
                shape = Corners.xs,
            )
            .graphicsLayer {
                compositingStrategy = if (segmentAlpha.value > 0f) {
                    CompositingStrategy.Offscreen
                } else {
                    CompositingStrategy.Auto
                }
            }
            .drawWithContent {
                drawContent()

                val alpha = segmentAlpha.value

                if (alpha > 0f) {
                    val progress = animatedFraction.value
                    val expected = animatedExpected.value
                    val waveCap = if (progress > 0f) 2.dp.toPx() else 0f
                    val progressEdge = progress * size.width + waveCap
                    val expectedEdge = expected * size.width
                    val segmentWidth = abs(expectedEdge - progressEdge)

                    val segmentStart = min(
                        progressEdge,
                        expectedEdge,
                    )

                    val left = if (layoutDirection == LayoutDirection.Rtl) {
                        size.width - segmentStart - segmentWidth
                    } else {
                        segmentStart
                    }

                    drawRect(
                        color = if (expected > progress) behindColor else aheadColor,
                        topLeft = Offset(
                            x = left,
                            y = 0f,
                        ),
                        size = Size(
                            width = segmentWidth,
                            height = size.height,
                        ),
                        alpha = alpha,
                        blendMode = BlendMode.SrcAtop,
                    )
                }
            },
        waveSpeed = 0.dp,
    )
}

internal fun showsPaceSegment(
    fraction: Float,
    expectedFraction: Float?,
): Boolean = expectedFraction != null && abs(expectedFraction - fraction) >= 0.005f
