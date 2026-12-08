package nl.rhaydus.softcover.core.diagnostics.data.datasource

internal fun interface DeviceInfoDataSource {
    fun headerLines(): List<String>
}
