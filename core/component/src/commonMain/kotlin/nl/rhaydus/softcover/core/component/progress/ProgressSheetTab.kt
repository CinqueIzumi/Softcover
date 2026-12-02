package nl.rhaydus.softcover.core.component.progress

enum class ProgressSheetTab(val tabName: String) {
    PAGE(tabName = "Page"),
    TIME(tabName = "Time"),
    PERCENTAGE(tabName = "Percentage"),
}

/**
 * This stored tab as a book shows it: Percentage needs a known total, and a tab the book does not
 * offer (a stored Page on an audiobook) falls back to its [primaryTab].
 */
fun ProgressSheetTab.shownFor(
    primaryTab: ProgressSheetTab,
    hasKnownTotal: Boolean,
): ProgressSheetTab = when {
    this == primaryTab -> this
    this == ProgressSheetTab.PERCENTAGE && hasKnownTotal -> this
    else -> primaryTab
}
