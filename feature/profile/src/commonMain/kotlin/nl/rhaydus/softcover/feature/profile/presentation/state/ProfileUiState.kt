package nl.rhaydus.softcover.feature.profile.presentation.state

import nl.rhaydus.softcover.core.component.callout.CalloutUiModel
import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.component.share.ShareCaptureState
import nl.rhaydus.softcover.core.component.share.ShareCardSheetUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetScaffoldUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetSession
import nl.rhaydus.softcover.core.component.topbar.TopBarUiModel
import nl.rhaydus.softcover.core.profile.domain.model.PagesRead
import nl.rhaydus.softcover.core.profile.domain.model.ReadingHistory
import nl.rhaydus.softcover.core.profile.domain.model.ReadingStats
import nl.rhaydus.softcover.core.profile.domain.model.UserProfileData
import nl.rhaydus.softcover.feature.profile.presentation.mapper.readingSummaryUiModel
import nl.rhaydus.toad.UiState

internal data class ProfileUiState(
    val userProfileData: UserProfileData? = null,
    val readingStats: ReadingStats? = null,
    val pagesRead: PagesRead? = null,
    val readingHistory: ReadingHistory? = null,

    val shareSheet: SheetSession<ShareCardSheetUiModel, Nothing> = SheetSession.Closed,

    val isShareSheetRequested: Boolean = false,
    val shareCapture: ShareCaptureState = ShareCaptureState(),
    val isLoading: Boolean = true,
    val libraryUpdate: CalloutUiModel? = null,

    /** Mapped by `ReadingSummaryCollector` off the reading history, the reading activity and today's date. */
    val readingSummary: ReadingSummaryUiModel = readingSummaryUiModel(
        history = null,
        activity = null,
        today = null,
    ),

    /** The current streak from `ReadingActivity`, written by `ReadingSummaryCollector`; 0 until it loads. */
    val currentStreakDays: Int = 0,

    val theReaderHeader: SectionHeaderUiModel = SectionHeaderUiModel.Section(eyebrow = "Reader"),
    val logOutSheet: SheetSession<SheetScaffoldUiModel, LogOut> = SheetSession.Closed,

    /** Both bars carry no title — the page's own masthead names it. */
    val topBar: TopBarUiModel = TopBarUiModel(),
) : UiState {
    val canShare: Boolean get() = readingStats != null && pagesRead != null && readingHistory != null && userProfileData != null

    val isReadingLifeLoading: Boolean
        get() = isLoading || readingStats == null || pagesRead == null || readingHistory == null
}
