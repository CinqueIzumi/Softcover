package nl.rhaydus.softcover.core.lists.data.model

import nl.rhaydus.softcover.core.domain.model.PrivacySetting

data class ListMetadata(
    val id: Int,
    val name: String,
    val slug: String,
    val ranked: Boolean,
    val privacy: PrivacySetting,
    val signature: String,
)
