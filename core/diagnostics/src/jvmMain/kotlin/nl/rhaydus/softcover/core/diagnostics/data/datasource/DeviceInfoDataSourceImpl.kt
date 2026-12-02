package nl.rhaydus.softcover.core.diagnostics.data.datasource

internal class DeviceInfoDataSourceImpl : DeviceInfoDataSource {
    override fun headerLines(): List<String> = listOf(
        "${System.getProperty("os.name")} ${System.getProperty("os.version")} (${System.getProperty("os.arch")})",
        "Java ${System.getProperty("java.version")}",
    )
}
