package nl.rhaydus.softcover.core.diagnostics.data.datasource

import platform.UIKit.UIDevice

internal class DeviceInfoDataSourceImpl : DeviceInfoDataSource {
    override fun headerLines(): List<String> {
        val device = UIDevice.currentDevice

        return listOf(
            "${device.systemName} ${device.systemVersion}",
            "Device ${device.model}",
        )
    }
}
