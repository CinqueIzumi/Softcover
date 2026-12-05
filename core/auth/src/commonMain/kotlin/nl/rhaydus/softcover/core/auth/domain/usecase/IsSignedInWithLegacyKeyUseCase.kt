package nl.rhaydus.softcover.core.auth.domain.usecase

import nl.rhaydus.softcover.core.domain.auth.AuthTokenProvider
import nl.rhaydus.softcover.core.domain.auth.CredentialKind

class IsSignedInWithLegacyKeyUseCase internal constructor(
    private val authTokenProvider: AuthTokenProvider,
) {
    suspend operator fun invoke(): Boolean = authTokenProvider.credentialKind() == CredentialKind.LEGACY_KEY
}
