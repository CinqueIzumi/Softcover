package nl.rhaydus.softcover.orchestration.presentation

import androidx.compose.runtime.Composable
import nl.rhaydus.softcover.feature.app_update.domain.model.AppUpdateConfirmation

@Composable
internal expect fun rememberConfirmAppUpdate(): (AppUpdateConfirmation) -> Unit
