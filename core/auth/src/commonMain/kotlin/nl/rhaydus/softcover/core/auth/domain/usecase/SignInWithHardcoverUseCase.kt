package nl.rhaydus.softcover.core.auth.domain.usecase

import nl.rhaydus.common.runCatchingLogged
import nl.rhaydus.softcover.core.auth.domain.model.SignInOutcome
import nl.rhaydus.softcover.core.auth.domain.repository.CredentialRepository

class SignInWithHardcoverUseCase internal constructor(
    private val authorizeWithHardcoverUseCase: AuthorizeWithHardcoverUseCase,
    private val credentialRepository: CredentialRepository,
) {
    suspend operator fun invoke(): Result<SignInOutcome> = runCatchingLogged {
        val credential = authorizeWithHardcoverUseCase().getOrThrow()
            ?: return@runCatchingLogged SignInOutcome.NOT_FINISHED

        credentialRepository.save(credential = credential)

        SignInOutcome.SIGNED_IN
    }
}
