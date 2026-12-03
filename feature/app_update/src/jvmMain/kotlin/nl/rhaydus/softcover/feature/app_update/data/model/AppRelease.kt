package nl.rhaydus.softcover.feature.app_update.data.model

/**
 * A provider-agnostic view of an available desktop release: the version to compare against the
 * running build, and the installer to download for the host OS.
 */
internal data class AppRelease(
    val version: String,
    val installerUrl: String,
    val installerFileName: String,
)
