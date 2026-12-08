package nl.rhaydus.softcover.feature.profile.presentation.state

import nl.rhaydus.softcover.core.component.callout.CalloutUiModel
import nl.rhaydus.softcover.core.component.callout.CalloutVariant
import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetFooterButton
import nl.rhaydus.softcover.core.component.sheet.SheetFooterEmphasis
import nl.rhaydus.softcover.core.component.sheet.SheetFooterUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetHeaderUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetScaffoldUiModel

internal fun profileShareSheetScaffold(): SheetScaffoldUiModel = SheetScaffoldUiModel(
    header = SheetHeaderUiModel(
        section = SectionHeaderUiModel.Section(
            eyebrow = "Share",
            headline = "Share your profile",
            description = "A card built from everything you've read this year.",
        ),
    ),
)

internal fun logOutSheet(unsyncedWriteCount: Int?): LogOutSheetUiModel = LogOutSheetUiModel(
    scaffold = SheetScaffoldUiModel(
        header = SheetHeaderUiModel(
            section = SectionHeaderUiModel.Section(
                eyebrow = "Account",
                headline = "Log out?",
                description = "Logging out deletes the books on this device. Everything that has synced stays " +
                    "on Hardcover, and signing back in brings it down again.",
            ),
        ),
        footer = SheetFooterUiModel.Stacked(
            primary = SheetFooterButton(
                label = "Log out and delete",
                dismissesSheet = true,
            ),
            secondary = SheetFooterButton(
                label = "Stay",
                dismissesSheet = true,
                emphasis = SheetFooterEmphasis.Outlined,
            ),
        ),
    ),
    deviceOnlyCallout = CalloutUiModel(
        variant = CalloutVariant.Neutral(),
        eyebrow = "Only on this device",
        body = "Some of what you add has no home on Hardcover. It lives only here, and logging out deletes it.",
    ),
    unsyncedLine = unsyncedLine(count = unsyncedWriteCount),
)

private fun unsyncedLine(count: Int?): String? = when {
    count == null ->
        "Softcover couldn't check for changes that haven't reached Hardcover. " +
            "Logging out now loses any that are waiting."

    count <= 0 -> null
    count == 1 -> "1 change hasn't reached Hardcover yet. Logging out now loses it."
    else -> "$count changes haven't reached Hardcover yet. Logging out now loses them."
}
