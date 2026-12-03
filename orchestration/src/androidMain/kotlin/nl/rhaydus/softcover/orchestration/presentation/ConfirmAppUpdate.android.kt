package nl.rhaydus.softcover.orchestration.presentation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import nl.rhaydus.softcover.feature.app_update.domain.model.AppUpdateConfirmation

@Composable
internal actual fun rememberConfirmAppUpdate(): (AppUpdateConfirmation) -> Unit {
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { }

    return remember(launcher) {
        { confirmation -> launcher.launch(IntentSenderRequest.Builder(confirmation.intentSender).build()) }
    }
}
