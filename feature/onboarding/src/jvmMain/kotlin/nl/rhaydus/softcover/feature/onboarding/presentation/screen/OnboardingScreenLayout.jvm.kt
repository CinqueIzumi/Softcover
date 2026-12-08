package nl.rhaydus.softcover.feature.onboarding.presentation.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nl.rhaydus.designsystem.component.DesktopVerticalScrollbar
import nl.rhaydus.designsystem.component.RhaydusButton
import nl.rhaydus.designsystem.model.ButtonSize
import nl.rhaydus.designsystem.model.ButtonStyle
import nl.rhaydus.designsystem.modifier.pointerHandCursor
import nl.rhaydus.designsystem.theme.Corners
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.text.SoftcoverText
import nl.rhaydus.softcover.core.designsystem.presentation.icon.SoftcoverIcon
import nl.rhaydus.softcover.core.designsystem.presentation.icon.drawableIconResource
import nl.rhaydus.softcover.core.designsystem.presentation.theme.editorialTypography
import nl.rhaydus.softcover.feature.onboarding.presentation.action.OnSignInCancelClickAction
import nl.rhaydus.softcover.feature.onboarding.presentation.action.OnSignInClickAction
import nl.rhaydus.softcover.feature.onboarding.presentation.action.OnSignInLinkCopiedAction
import nl.rhaydus.softcover.feature.onboarding.presentation.action.OnboardingAction
import nl.rhaydus.softcover.feature.onboarding.presentation.state.OnboardingUiState
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal actual fun OnboardingScreenLayout(
    state: OnboardingUiState,
    runAction: (action: OnboardingAction) -> Unit,
    openUrl: (String) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val scrollState = rememberScrollState()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(
                        horizontal = Spacing.gutter,
                        vertical = Spacing.x5l,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 440.dp),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xl),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        SoftcoverText(
                            text = "Book smart.",
                            style = MaterialTheme.editorialTypography.display.copy(
                                fontSize = 54.sp,
                                lineHeight = 54.sp,
                                letterSpacing = (-1.2).sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        SoftcoverText(
                            text = "Keep a record of every book you read, and find the next one worth reading.",
                            style = MaterialTheme.editorialTypography.bodyLarge.copy(
                                fontSize = 18.sp,
                                lineHeight = 28.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    val fadeSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

                    AnimatedContent(
                        targetState = state.signInInFlight,
                        modifier = Modifier.fillMaxWidth(),
                        transitionSpec = {
                            fadeIn(animationSpec = fadeSpec) togetherWith fadeOut(animationSpec = fadeSpec)
                        },
                        label = "DesktopSignIn",
                    ) { waiting ->
                        if (waiting) {
                            WaitingForBrowser(
                                pendingAuthorizationUrl = state.pendingAuthorizationUrl,
                                linkCopied = state.signInLinkCopied,
                                runAction = runAction,
                                openUrl = openUrl,
                            )
                        } else {
                            ReadyToSignIn(
                                notice = state.signInNotice,
                                runAction = runAction,
                            )
                        }
                    }
                }
            }

            DesktopVerticalScrollbar(
                scrollState = scrollState,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .padding(vertical = Spacing.xxs),
            )
        }
    }
}

@Composable
private fun ReadyToSignIn(
    notice: String?,
    runAction: (action: OnboardingAction) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            ConnectPoint(
                title = "Your Hardcover account holds your library",
                body = "Your books, shelves, progress and reviews are stored there. " +
                    "Softcover reads and updates them.",
            )

            ConnectPoint(
                title = "Not an official Hardcover app",
                body = "Softcover is independent. Hardcover doesn't make or support it.",
            )

            ConnectPoint(
                title = "Emails come from Hardcover",
                body = "Any email about your account is sent by Hardcover. Softcover never emails you.",
            )
        }

        SoftcoverText(
            text = "You sign in on Hardcover's own page in your browser, and Softcover never sees your " +
                "password. No account yet? You can create one there.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        RhaydusButton(
            style = ButtonStyle.FILLED,
            onClick = { runAction(OnSignInClickAction) },
            size = ButtonSize.M,
            modifier = Modifier.pointerHandCursor(),
        ) {
            SoftcoverText(text = "Sign in with Hardcover")

            Spacer(modifier = Modifier.width(Spacing.xs))

            val openIcon = drawableIconResource(
                icon = SoftcoverIcon.OpenInNew,
                contentDescription = "",
            )

            Icon(
                painter = openIcon.getIconPainter(),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        }

        if (notice != null) {
            SoftcoverText(
                text = notice,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun ConnectPoint(
    title: String,
    body: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxxs)) {
        SoftcoverText(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )

        SoftcoverText(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WaitingForBrowser(
    pendingAuthorizationUrl: String?,
    linkCopied: Boolean,
    runAction: (action: OnboardingAction) -> Unit,
    openUrl: (String) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = Corners.lg,
    ) {
        Column(
            modifier = Modifier.padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularWavyProgressIndicator(modifier = Modifier.size(20.dp))

                SoftcoverText(
                    text = "Finish in your browser",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            SoftcoverText(
                text = "Hardcover is open in your browser. Approve Softcover there, and sign-in finishes " +
                    "here on its own.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (pendingAuthorizationUrl != null) {
                val linkStyles = TextLinkStyles(
                    style = SpanStyle(
                        color = MaterialTheme.colorScheme.primary,
                        textDecoration = TextDecoration.Underline,
                    ),
                )

                val browserHelp = buildAnnotatedString {
                    append("Browser didn't open? ")

                    withLink(
                        LinkAnnotation.Clickable(
                            tag = "open",
                            styles = linkStyles,
                            linkInteractionListener = { openUrl(pendingAuthorizationUrl) },
                        ),
                    ) {
                        append("Open the page again")
                    }

                    append(" or ")

                    withLink(
                        LinkAnnotation.Clickable(
                            tag = "copy",
                            styles = linkStyles,
                            linkInteractionListener = {
                                Toolkit.getDefaultToolkit().systemClipboard.setContents(
                                    StringSelection(pendingAuthorizationUrl),
                                    null,
                                )

                                runAction(OnSignInLinkCopiedAction)
                            },
                        ),
                    ) {
                        append(if (linkCopied) "link copied" else "copy the link")
                    }

                    append(".")
                }

                SoftcoverText(
                    text = browserHelp,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            RhaydusButton(
                label = "Cancel",
                style = ButtonStyle.OUTLINED,
                onClick = { runAction(OnSignInCancelClickAction) },
                size = ButtonSize.M,
                modifier = Modifier
                    .padding(top = Spacing.xs)
                    .pointerHandCursor(),
            )
        }
    }
}
