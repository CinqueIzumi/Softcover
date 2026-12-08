package nl.rhaydus.softcover.core.auth.domain.usecase

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.auth.domain.launcher.AuthorizationLauncher

class ObserveInterruptedSignInUseCase internal constructor(
    private val authorizationLauncher: AuthorizationLauncher,
) {
    operator fun invoke(): Flow<Boolean> = authorizationLauncher.hasInterruptedRedirect
}
