package nl.rhaydus.softcover.core.domain.model

data class PoolSummary(
    val size: Int,
    val idSum: Long,
) {
    companion object {
        val Empty = PoolSummary(
            size = 0,
            idSum = 0,
        )
    }
}
