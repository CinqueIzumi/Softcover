package nl.rhaydus.softcover.orchestration.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import nl.rhaydus.softcover.feature.app_update.domain.model.AppUpdateConfirmation

@Composable
internal actual fun rememberConfirmAppUpdate(): (AppUpdateConfirmation) -> Unit = remember { {} }
