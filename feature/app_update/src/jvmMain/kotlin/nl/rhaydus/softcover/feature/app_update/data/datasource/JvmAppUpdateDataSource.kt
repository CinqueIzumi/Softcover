package nl.rhaydus.softcover.feature.app_update.data.datasource

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.common.AppLog
import nl.rhaydus.common.runCatchingLogged
import nl.rhaydus.softcover.core.domain.app.AppVersionProvider
import nl.rhaydus.softcover.core.domain.app.VersionComparator
import nl.rhaydus.softcover.core.domain.model.AppUpdateState
import nl.rhaydus.softcover.feature.app_update.data.install.DesktopInstallerLauncher
import nl.rhaydus.softcover.feature.app_update.data.model.AppRelease
import nl.rhaydus.softcover.feature.app_update.data.release.ReleaseSource
import nl.rhaydus.softcover.feature.app_update.domain.model.AppUpdateConfirmation
import java.io.File
import kotlin.system.exitProcess

/**
 * Desktop self-updater — the `AppUpdateDataSource` seam Android backs with Play. The desktop
 * distribution ships as jpackage installers, so this drives an *assisted* update: check the latest
 * release, download its installer, and — on the user's confirmation — launch it and exit so it can
 * replace the running app.
 *
 * It maps onto the shared [AppUpdateState] machine so the common repository, use cases, and
 * snackbar/settings UI light up unchanged: [checkForUpdate] → `Available`, [startUpdate] →
 * `Downloading` → `Downloaded`, [completeUpdate] launches the installer. Any failure resolves to
 * `Failed` (download/launch) or `Idle` (check). The release provider is reached through
 * [ReleaseSource], so nothing here is GitHub-specific.
 */
internal class JvmAppUpdateDataSource(
    private val appVersionProvider: AppVersionProvider,
    private val releaseSource: ReleaseSource,
    private val installerLauncher: DesktopInstallerLauncher,
    appDispatchers: AppDispatchers,
    private val appDataDirectory: String,
) : AppUpdateDataSource, AutoCloseable {
    private val scope = CoroutineScope(SupervisorJob() + appDispatchers.io)

    private val _updateState = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    override val updateState = _updateState.asStateFlow()

    private var pendingRelease: AppRelease? = null
    private var downloadedInstaller: File? = null

    // Cancels the update state-machine scope so the desktop shutdown path leaves no updater work
    // running. The release provider's HTTP client is left for `exitProcess(0)` to reclaim — its
    // threads are daemon and closing it can block on an in-flight download (see GitHubReleaseSource).
    override fun close() {
        scope.cancel()
    }

    override suspend fun checkForUpdate() {
        // Fail soft: a throw from the release provider (e.g. a runtime that stripped java.net.http)
        // degrades the check to `Idle` rather than escaping into composition and crashing the app.
        val release = runCatchingLogged("Desktop update check failed.") {
            releaseSource.fetchLatestRelease()
        }.getOrNull()

        val isNewer = release != null &&
            VersionComparator.isNewer(
                candidate = release.version,
                current = appVersionProvider.versionInfo.name,
            )

        if (isNewer) {
            pendingRelease = release
            _updateState.value = AppUpdateState.Available
        } else {
            _updateState.value = AppUpdateState.Idle
        }
    }

    /**
     * Downloads the installer resolved by [checkForUpdate] in the background, moving the state to
     * `Downloading` then `Downloaded` (or `Failed`). A no-op if nothing is pending or a download is
     * already underway. Always returns null: desktop needs no confirmation from the user's side.
     */
    override suspend fun startUpdate(): AppUpdateConfirmation? {
        val release = pendingRelease ?: return null

        if (_updateState.value is AppUpdateState.Downloading) return null

        _updateState.value = AppUpdateState.Downloading(
            bytesDownloaded = 0,
            totalBytes = null,
        )

        var lastPercent = -1L
        var totalKnown = false

        scope.launch {
            val installer = releaseSource.downloadInstaller(
                release = release,
                destinationDirectory = appDataDirectory,
                onProgress = { bytesDownloaded, totalBytes ->
                    val percent = if (totalBytes != null) bytesDownloaded * 100 / totalBytes else -1L
                    val totalBecameKnown = totalBytes != null && totalKnown.not()

                    if (percent != lastPercent || totalBecameKnown) {
                        lastPercent = percent
                        totalKnown = totalBytes != null

                        _updateState.value = AppUpdateState.Downloading(
                            bytesDownloaded = bytesDownloaded,
                            totalBytes = totalBytes,
                        )
                    }
                },
            )

            if (installer != null) {
                downloadedInstaller = installer
                _updateState.value = AppUpdateState.Downloaded
            } else {
                AppLog.e("Failed to download the desktop update installer.")

                _updateState.value = AppUpdateState.Failed
            }
        }

        return null
    }

    override fun completeUpdate() {
        val installer = downloadedInstaller ?: return

        if (installerLauncher.launch(installer)) {
            exitProcess(0)
        } else {
            AppLog.e("Failed to launch the downloaded desktop update installer.")

            _updateState.value = AppUpdateState.Failed
        }
    }
}
