package nl.rhaydus.softcover.feature.onboarding.presentation.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.launch
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.designsystem.theme.StandardPreview
import nl.rhaydus.softcover.core.component.header.SectionHeader
import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.component.text.SoftcoverText
import nl.rhaydus.softcover.core.designsystem.presentation.icon.SoftcoverIcon
import nl.rhaydus.softcover.core.designsystem.presentation.icon.drawableIconResource
import nl.rhaydus.softcover.core.designsystem.presentation.theme.SoftcoverTheme
import nl.rhaydus.softcover.core.designsystem.presentation.theme.editorialTypography
import nl.rhaydus.softcover.core.designsystem.presentation.theme.tabularFigures
import nl.rhaydus.softcover.feature.onboarding.presentation.action.OnSignInClickAction
import nl.rhaydus.softcover.feature.onboarding.presentation.action.OnboardingAction
import nl.rhaydus.softcover.feature.onboarding.presentation.model.IntroScreen
import nl.rhaydus.softcover.feature.onboarding.presentation.screen.section.PrimaryActionFooterRow
import nl.rhaydus.softcover.feature.onboarding.presentation.state.OnboardingUiState

private val PAGE_NUMBERS = listOf(1, 2, 3)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal actual fun OnboardingScreenLayout(
    state: OnboardingUiState,
    runAction: (action: OnboardingAction) -> Unit,
    openUrl: (String) -> Unit,
) {
    val pages = IntroScreen.entries
    val pagerState = rememberPagerState { pages.size }

    val scope = rememberCoroutineScope()

    fun navigateToPage(index: Int) {
        scope.launch { pagerState.animateScrollToPage(page = index) }
    }

    val previousPageBackState = rememberNavigationEventState(NavigationEventInfo.None)

    NavigationBackHandler(
        state = previousPageBackState,
        isBackEnabled = pagerState.currentPage > 0,
        onBackCancelled = {},
        onBackCompleted = { navigateToPage(index = pagerState.currentPage - 1) },
    )

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
        ) {
            // Persistent chrome, rendered once above the pager (not per-page) so it never shifts as
            // pages swipe — only the header and the folio's active digit track the pager below.
            OnboardingTopBar(
                header = state.pageHeaders.getValue(pages[pagerState.currentPage]),
                activePage = pagerState.currentPage + 1,
                modifier = Modifier
                    .padding(horizontal = Spacing.gutter)
                    .padding(top = Spacing.xl),
            )

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) { page ->
                when (pages[page]) {
                    IntroScreen.FIRST -> {
                        FirstIntroScreen(
                            onBeginClick = { navigateToPage(index = 1) },
                            onSkipClick = { navigateToPage(index = 2) },
                        )
                    }

                    IntroScreen.SECOND -> {
                        SecondIntroScreen(
                            onContinueClick = { navigateToPage(index = 2) },
                            onBackClick = { navigateToPage(index = 0) },
                        )
                    }

                    IntroScreen.THIRD -> {
                        ThirdIntroScreen(
                            state = state,
                            runAction = runAction,
                            onBackClick = { navigateToPage(index = 1) },
                        )
                    }
                }
            }
        }
    }
}

/**
 * The persistent chrome above the pager: a [SectionHeader] on the left and the "01 — 02 — 03" folio
 * indicator on the right. Rendered once above the pager rather than per-page, so its position never
 * shifts as pages swipe — only the [header] cross-fades, accent bar included, and the folio's active
 * digit updates as the pager settles on a new page. Back/Skip live only in [PrimaryActionFooterRow],
 * never here.
 */
@Composable
private fun OnboardingTopBar(
    header: SectionHeaderUiModel.Section,
    activePage: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val fadeSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

        AnimatedContent(
            targetState = header,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                fadeIn(animationSpec = fadeSpec) togetherWith fadeOut(animationSpec = fadeSpec)
            },
            label = "OnboardingTopBarHeader",
        ) { pageHeader ->
            SectionHeader(model = pageHeader)
        }

        FolioIndicator(activePage = activePage)
    }
}

@Composable
private fun FolioIndicator(activePage: Int) {
    val dashColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.outlineVariant

    val folioText = buildAnnotatedString {
        PAGE_NUMBERS.forEachIndexed { index, page ->
            if (index > 0) {
                withStyle(style = SpanStyle(color = dashColor)) {
                    append(" — ")
                }
            }

            withStyle(style = SpanStyle(color = if (page == activePage) activeColor else inactiveColor)) {
                append("0$page")
            }
        }
    }

    SoftcoverText(
        text = folioText,
        style = MaterialTheme.editorialTypography.eyebrow.copy(
            letterSpacing = 2.sp,
        ).tabularFigures(),
    )
}

@Composable
private fun FirstIntroScreen(
    onBeginClick: () -> Unit,
    onSkipClick: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // The single decorative flourish for this page: a low-alpha primary quote glyph bleeding off
        // the top-left edge. Static (not `quoteGlyphSway()` — that sway is scoped to empty-state
        // glyphs), so it is marked decorative and dropped from the semantics tree.
        SoftcoverText(
            text = "“",
            style = MaterialTheme.editorialTypography.quoteGlyph.copy(fontSize = 340.sp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
            modifier = Modifier
                .offset(
                    x = -Spacing.lg,
                    y = 96.dp,
                )
                .clearAndSetSemantics {},
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = Spacing.gutter),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
            ) {
                SoftcoverText(
                    text = "Book\nsmart.",
                    style = MaterialTheme.editorialTypography.display.copy(
                        fontSize = 76.sp,
                        lineHeight = 72.sp,
                        letterSpacing = (-1.8).sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Spacer(modifier = Modifier.height(Spacing.md))

                SoftcoverText(
                    text = "Keep a record of every book you read, and find the next one worth reading.",
                    style = MaterialTheme.editorialTypography.bodyLarge.copy(
                        fontSize = 18.sp,
                        lineHeight = 28.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.widthIn(max = 300.dp),
                )
            }

            PrimaryActionFooterRow(
                buttonLabel = "Begin",
                onButtonClick = onBeginClick,
                showTrailingArrow = true,
                trailingLabel = "Skip",
                onTrailingClick = onSkipClick,
                modifier = Modifier.padding(bottom = Spacing.md),
            )
        }
    }
}

@Composable
private fun SecondIntroScreen(
    onContinueClick: () -> Unit,
    onBackClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = Spacing.gutter),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
        ) {
            SoftcoverText(
                text = "Powered by Hardcover.",
                style = MaterialTheme.editorialTypography.display.copy(
                    fontSize = 54.sp,
                    lineHeight = 54.sp,
                    letterSpacing = (-1.2).sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )

            Spacer(modifier = Modifier.height(Spacing.md))

            WavyConnector()

            Spacer(modifier = Modifier.height(Spacing.xl))

            Column(verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
                ConnectPoint(
                    icon = SoftcoverIcon.Account,
                    title = "Your Hardcover account holds your library",
                    body = "Your books, shelves, progress and reviews are stored there. " +
                        "Softcover reads and updates them.",
                )

                ConnectPoint(
                    icon = SoftcoverIcon.Info,
                    title = "Not an official Hardcover app",
                    body = "Softcover is independent. Hardcover doesn't make or support it.",
                )

                ConnectPoint(
                    icon = SoftcoverIcon.Mail,
                    title = "Emails come from Hardcover",
                    body = "Any email about your account is sent by Hardcover. Softcover never emails you.",
                )
            }
        }

        PrimaryActionFooterRow(
            buttonLabel = "Continue",
            onButtonClick = onContinueClick,
            showTrailingArrow = true,
            trailingLabel = "Back",
            onTrailingClick = onBackClick,
            modifier = Modifier.padding(bottom = Spacing.md),
        )
    }
}

/**
 * The mandated sine motif that literally links the two wordmarks: a static `outlineVariant` track with
 * a `primary` wave drawn over it. No reusable static wavy-line primitive exists in the foundation or
 * this app — the only wavy component is Material3's `LinearWavyProgressIndicator`, which is tied to
 * animated progress state (used unchanged in `LoadingSheet`) and not a fit for a static
 * decorative connector — so this is a small bespoke `Canvas`, scoped to this single screen.
 */
@Composable
private fun WavyConnector() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        SoftcoverText(
            text = "SOFTCOVER",
            style = MaterialTheme.editorialTypography.eyebrowSmall.copy(
                letterSpacing = 1.8.sp,
                lineHeight = 14.sp,
            ),
            color = MaterialTheme.colorScheme.onSurface,
        )

        WavySineLine(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = Spacing.xs)
                .height(14.dp),
        )

        SoftcoverText(
            text = "HARDCOVER",
            style = MaterialTheme.editorialTypography.eyebrowSmall.copy(
                letterSpacing = 1.8.sp,
                lineHeight = 14.sp,
            ),
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun WavySineLine(modifier: Modifier = Modifier) {
    val waveColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(modifier = modifier.fillMaxWidth()) {
        val trackY = size.height / 2

        drawLine(
            color = trackColor,
            start = Offset(
                0f,
                trackY,
            ),
            end = Offset(
                size.width,
                trackY,
            ),
            strokeWidth = 1.5.dp.toPx(),
        )

        val amplitude = size.height * 0.35f
        val waveCount = 3
        val segmentWidth = size.width / (waveCount * 2)

        val wavePath = Path().apply {
            moveTo(
                0f,
                trackY,
            )

            for (segment in 0 until waveCount * 2) {
                val nextX = (segment + 1) * segmentWidth
                val controlX = nextX - segmentWidth / 2
                val direction = if (segment % 2 == 0) -1f else 1f

                quadraticTo(
                    x1 = controlX,
                    y1 = trackY + direction * amplitude,
                    x2 = nextX,
                    y2 = trackY,
                )
            }
        }

        drawPath(
            path = wavePath,
            color = waveColor,
            style = Stroke(
                width = 1.5.dp.toPx(),
                cap = StrokeCap.Round,
            ),
        )
    }
}

@Composable
private fun ConnectPoint(
    icon: SoftcoverIcon,
    title: String,
    body: String,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
        val iconResource = drawableIconResource(
            icon = icon,
            contentDescription = "",
        )

        Icon(
            painter = iconResource.getIconPainter(),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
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
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ThirdIntroScreen(
    state: OnboardingUiState,
    runAction: (action: OnboardingAction) -> Unit,
    onBackClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = Spacing.gutter),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
        ) {
            SoftcoverText(
                text = "Sign in with Hardcover.",
                style = MaterialTheme.editorialTypography.display.copy(
                    fontSize = 54.sp,
                    lineHeight = 54.sp,
                    letterSpacing = (-1.2).sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )

            Spacer(modifier = Modifier.height(Spacing.md))

            SoftcoverText(
                text = "Use your Hardcover account. If you don't have one yet, you can create one on " +
                    "Hardcover's page.",
                style = MaterialTheme.editorialTypography.bodyLarge.copy(
                    fontSize = 18.sp,
                    lineHeight = 28.sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.widthIn(max = 308.dp),
            )
        }

        Column(
            modifier = Modifier.padding(bottom = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val lockIcon = drawableIconResource(
                    icon = SoftcoverIcon.Lock,
                    contentDescription = "",
                )

                Icon(
                    painter = lockIcon.getIconPainter(),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )

                SoftcoverText(
                    text = "You sign in on Hardcover's own page. Softcover never sees your password.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            PrimaryActionFooterRow(
                buttonLabel = if (state.signInInFlight) "Signing in…" else "Sign in with Hardcover",
                onButtonClick = { runAction(OnSignInClickAction) },
                busy = state.signInInFlight,
                showTrailingArrow = state.signInInFlight.not(),
                trailingLabel = "Back",
                onTrailingClick = onBackClick,
            )

            val noticeSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

            AnimatedContent(
                targetState = state.signInNotice,
                transitionSpec = {
                    fadeIn(animationSpec = noticeSpec) togetherWith fadeOut(animationSpec = noticeSpec)
                },
                label = "SignInNotice",
            ) { notice ->
                if (notice != null) {
                    SoftcoverText(
                        text = notice,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@StandardPreview
@Composable
private fun FirstIntroScreenPreview() {
    SoftcoverTheme {
        OnboardingScreenLayout(
            state = OnboardingUiState(),
            runAction = {},
            openUrl = {},
        )
    }
}
