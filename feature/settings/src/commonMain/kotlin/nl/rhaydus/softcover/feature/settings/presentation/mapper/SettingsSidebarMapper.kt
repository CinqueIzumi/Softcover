package nl.rhaydus.softcover.feature.settings.presentation.mapper

import kotlinx.collections.immutable.persistentListOf
import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.component.sidebar.SidebarRowUiModel
import nl.rhaydus.softcover.core.component.sidebar.SidebarRowVariant
import nl.rhaydus.softcover.core.component.sidebar.SidebarSectionUiModel
import nl.rhaydus.softcover.core.component.sidebar.SidebarUiModel
import nl.rhaydus.softcover.core.designsystem.presentation.icon.SoftcoverIcon
import nl.rhaydus.softcover.feature.settings.presentation.model.SettingsSidebarKey
import nl.rhaydus.softcover.feature.settings.presentation.screen.SettingsCategory

internal fun settingsSidebarFor(selectedCategory: SettingsCategory): SidebarUiModel<SettingsSidebarKey> = SidebarUiModel(
    sections = persistentListOf(
        SidebarSectionUiModel(
            label = SectionHeaderUiModel.Label(eyebrow = "Account"),
            rows = persistentListOf(
                SidebarRowUiModel(
                    key = SettingsSidebarKey.Profile,
                    label = "Your profile",
                    icon = SoftcoverIcon.Account,
                    variant = SidebarRowVariant.Push,
                ),
            ),
        ),
        SidebarSectionUiModel(
            label = SectionHeaderUiModel.Label(eyebrow = "Personalisation"),
            rows = persistentListOf(
                SidebarRowUiModel(
                    key = SettingsSidebarKey.Category(category = SettingsCategory.APPEARANCE),
                    label = "Appearance",
                    icon = SoftcoverIcon.Palette,
                    variant = SidebarRowVariant.Destination(selected = selectedCategory == SettingsCategory.APPEARANCE),
                ),
                SidebarRowUiModel(
                    key = SettingsSidebarKey.Category(category = SettingsCategory.LIBRARY_TABS),
                    label = "Library tabs",
                    icon = SoftcoverIcon.Shelf,
                    variant = SidebarRowVariant.Destination(selected = selectedCategory == SettingsCategory.LIBRARY_TABS),
                ),
                SidebarRowUiModel(
                    key = SettingsSidebarKey.HiddenSuggestions,
                    label = "Hidden suggestions",
                    icon = SoftcoverIcon.FilterList,
                    variant = SidebarRowVariant.Push,
                ),
            ),
        ),
        SidebarSectionUiModel(
            label = SectionHeaderUiModel.Label(eyebrow = "Your private data"),
            rows = persistentListOf(
                SidebarRowUiModel(
                    key = SettingsSidebarKey.People,
                    label = "People",
                    icon = SoftcoverIcon.Group,
                    variant = SidebarRowVariant.Push,
                ),
                SidebarRowUiModel(
                    key = SettingsSidebarKey.Category(category = SettingsCategory.CURRENCY),
                    label = "Currency",
                    icon = SoftcoverIcon.Euro,
                    variant = SidebarRowVariant.Destination(selected = selectedCategory == SettingsCategory.CURRENCY),
                ),
                SidebarRowUiModel(
                    key = SettingsSidebarKey.Category(category = SettingsCategory.MOODS),
                    label = "Moods along the way",
                    icon = SoftcoverIcon.Mood,
                    variant = SidebarRowVariant.Destination(selected = selectedCategory == SettingsCategory.MOODS),
                ),
            ),
        ),
        SidebarSectionUiModel(
            label = SectionHeaderUiModel.Label(eyebrow = "About"),
            rows = persistentListOf(
                SidebarRowUiModel(
                    key = SettingsSidebarKey.Category(category = SettingsCategory.ABOUT),
                    label = "About",
                    icon = SoftcoverIcon.Info,
                    variant = SidebarRowVariant.Destination(selected = selectedCategory == SettingsCategory.ABOUT),
                ),
                SidebarRowUiModel(
                    key = SettingsSidebarKey.Category(category = SettingsCategory.WHATS_NEW),
                    label = "What's new",
                    icon = SoftcoverIcon.LibraryBooks,
                    variant = SidebarRowVariant.Destination(selected = selectedCategory == SettingsCategory.WHATS_NEW),
                ),
                SidebarRowUiModel(
                    key = SettingsSidebarKey.Category(category = SettingsCategory.ROADMAP),
                    label = "Roadmap",
                    icon = SoftcoverIcon.Explore,
                    variant = SidebarRowVariant.Destination(selected = selectedCategory == SettingsCategory.ROADMAP),
                ),
            ),
        ),
    ),
)
