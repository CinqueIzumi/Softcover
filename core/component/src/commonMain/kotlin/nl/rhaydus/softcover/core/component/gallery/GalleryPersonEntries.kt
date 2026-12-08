package nl.rhaydus.softcover.core.component.gallery

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import nl.rhaydus.softcover.core.component.person.PersonForm
import nl.rhaydus.softcover.core.component.person.PersonFormUiModel
import nl.rhaydus.softcover.core.component.person.PersonRow
import nl.rhaydus.softcover.core.component.person.PersonRowUiModel

internal val personEntries: ImmutableList<GalleryEntry> = persistentListOf(
    galleryEntry(
        name = "PersonRow",
        family = GalleryFamily.PERSON,
        blurb = "A person in a list: a pick row with a selection tick for a sheet, or a link row with a " +
            "caption that opens their page.",
        previews = PersonRowUiModel,
        content = { model, modifier ->
            PersonRow(
                model = model,
                onEvent = {},
                modifier = modifier,
            )
        },
    ),
    galleryEntry(
        name = "PersonForm",
        family = GalleryFamily.PERSON,
        blurb = "The body of an add or edit person sheet: an avatar that follows the name, how the reader " +
            "knows them, and an optional note kept with one book.",
        previews = PersonFormUiModel,
        content = { model, modifier ->
            PersonForm(
                model = model,
                onEvent = {},
                modifier = modifier,
            )
        },
    ),
)
