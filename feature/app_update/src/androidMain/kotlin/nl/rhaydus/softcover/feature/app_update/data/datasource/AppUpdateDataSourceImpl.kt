package nl.rhaydus.softcover.feature.app_update.data.datasource

import android.content.IntentSender
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.common.IntentSenderForResultStarter
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.android.play.core.ktx.requestAppUpdateInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import nl.rhaydus.common.AppLog
import nl.rhaydus.softcover.core.domain.model.AppUpdateState
import nl.rhaydus.softcover.feature.app_update.domain.model.AppUpdateConfirmation

internal class AppUpdateDataSourceImpl(private val appUpdateManager: AppUpdateManager) : AppUpdateDataSource {
    private val _updateState = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    override val updateState = _updateState.asStateFlow()

    private val installListener = InstallStateUpdatedListener { state ->
        when (state.installStatus()) {
            InstallStatus.DOWNLOADING -> _updateState.value = AppUpdateState.Downloading(
                bytesDownloaded = state.bytesDownloaded(),
                totalBytes = state.totalBytesToDownload().takeIf { it > 0 },
            )

            InstallStatus.DOWNLOADED -> _updateState.value = AppUpdateState.Downloaded
            InstallStatus.FAILED -> _updateState.value = AppUpdateState.Failed
            InstallStatus.CANCELED -> _updateState.value = AppUpdateState.Idle
            InstallStatus.INSTALLED -> _updateState.value = AppUpdateState.Idle
            else -> Unit
        }
    }

    init {
        appUpdateManager.registerListener(installListener)
    }

    override suspend fun checkForUpdate() {
        runCatching {
            appUpdateManager.requestAppUpdateInfo()
        }.onSuccess { info ->
            when {
                info.installStatus() == InstallStatus.DOWNLOADED -> {
                    _updateState.value = AppUpdateState.Downloaded
                }

                info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                    info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) -> {
                    _updateState.value = AppUpdateState.Available
                }

                else -> {
                    _updateState.value = AppUpdateState.Idle
                }
            }
        }.onFailure {
            AppLog.e(
                it,
                "Failed to check for app update",
            )

            _updateState.value = AppUpdateState.Idle
        }
    }

    override suspend fun startUpdate(): AppUpdateConfirmation? {
        val info = appUpdateManager.requestAppUpdateInfo()

        var intentSender: IntentSender? = null

        appUpdateManager.startUpdateFlowForResult(
            info,
            IntentSenderForResultStarter { sender, _, _, _, _, _, _ -> intentSender = sender },
            AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build(),
            UPDATE_REQUEST_CODE,
        )

        return intentSender?.let(::AppUpdateConfirmation)
    }

    override fun completeUpdate() {
        appUpdateManager.completeUpdate()
    }

    fun forceState(state: AppUpdateState) {
        _updateState.value = state
    }

    private companion object {
        const val UPDATE_REQUEST_CODE = 0
    }
}
