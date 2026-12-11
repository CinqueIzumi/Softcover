package nl.rhaydus.softcover.core.database.mapper

import nl.rhaydus.softcover.core.database.model.BookUserTagEntity
import nl.rhaydus.softcover.core.domain.model.TagCategory
import nl.rhaydus.softcover.core.domain.model.UserTag

fun BookUserTagEntity.toModel(): UserTag = UserTag(
    name = name,
    category = TagCategory.fromName(category),
    spoiler = spoiler,
)

fun List<BookUserTagEntity>.toSortedModels(): List<UserTag> = map { it.toModel() }
    .sortedWith(
        compareBy<UserTag> { it.category.ordinal }
            .thenBy { it.name.lowercase() },
    )
