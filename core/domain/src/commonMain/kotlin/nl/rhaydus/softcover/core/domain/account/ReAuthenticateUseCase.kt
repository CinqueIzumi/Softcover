package nl.rhaydus.softcover.core.domain.account

/**
 * Re-authenticates through the Hardcover browser sign-in without the destructive logout. A sign-in as
 * a different account is refused: the new credential is revoked without being stored and nothing local is wiped.
 */
interface ReAuthenticateUseCase {
    suspend operator fun invoke(): Result<ReAuthOutcome>
}
