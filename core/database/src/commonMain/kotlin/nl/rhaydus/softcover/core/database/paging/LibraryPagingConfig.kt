package nl.rhaydus.softcover.core.database.paging

import androidx.paging.PagingConfig

val libraryPagingConfig: PagingConfig = PagingConfig(
    pageSize = 60,
    enablePlaceholders = true,
    maxSize = 300,
)
