package nl.rhaydus.softcover.core.auth.domain.usecase

import nl.rhaydus.common.runCatchingLogged
import nl.rhaydus.softcover.core.auth.domain.exception.AuthorizationRejectedException
import nl.rhaydus.softcover.core.auth.domain.launcher.AuthorizationLauncher
import nl.rhaydus.softcover.core.auth.domain.repository.CredentialRepository
import nl.rhaydus.softcover.core.domain.auth.Credential
import nl.rhaydus.softcover.core.network.helper.queryParameters

private const val ISSUER = "https://api.hardcover.app"
private const val ACCESS_DENIED = "access_denied"

private val SCOPES = listOf(
    "read:catalog",
    "read:library",
    "read:journal",
    "read:lists",
    "read:me",
    "read:vibes",
    "read:social",
    "read:users",
    "write:library",
    "write:reviews",
    "write:lists",
    "write:catalog:append",
    "offline_access",
)

class AuthorizeWithHardcoverUseCase internal constructor(
    private val credentialRepository: CredentialRepository,
    private val authorizationLauncher: AuthorizationLauncher,
) {
    suspend operator fun invoke(): Result<Credential.OAuth?> = runCatchingLogged {
        val redirect = authorizationLauncher.consumeInterruptedRedirect() ?: launchAuthorization()

        redirect?.let { completeAuthorization(redirect = it) }
    }

    private suspend fun launchAuthorization(): String? {
        val authorizationUrl = credentialRepository.startAuthorization(
            redirectUri = authorizationLauncher.redirectUri,
            scopes = SCOPES,
        )

        return authorizationLauncher.launch(authorizationUrl = authorizationUrl)
    }

    private suspend fun completeAuthorization(redirect: String): Credential.OAuth? {
        val parameters = redirect.queryParameters()
        val expectedState = credentialRepository.getPendingAuthorizationState()

        // The pending sign-in is left in place on a mismatch, so a forged deep link cannot cancel a real one.
        if (expectedState == null || parameters["state"] != expectedState) {
            throw AuthorizationRejectedException("The sign-in redirect does not belong to the sign-in this app started")
        }

        if (parameters["iss"] != ISSUER) {
            throw AuthorizationRejectedException("The sign-in redirect was not issued by Hardcover")
        }

        val error = parameters["error"]

        // Declining is the reader's choice, so it ends as not finished rather than as a failure.
        if (error == ACCESS_DENIED) return null

        if (error != null) throw AuthorizationRejectedException("Hardcover refused the sign-in: $error")

        val code = parameters["code"]
            ?: throw AuthorizationRejectedException("The sign-in redirect carries no authorization code")

        return credentialRepository.completeAuthorization(code = code)
    }
}
