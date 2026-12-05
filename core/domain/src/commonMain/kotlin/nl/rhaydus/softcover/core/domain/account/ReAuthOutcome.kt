package nl.rhaydus.softcover.core.domain.account

sealed interface ReAuthOutcome {
    data object SignedIn : ReAuthOutcome

    data object NotFinished : ReAuthOutcome

    data class DifferentAccount(val expectedUsername: String?) : ReAuthOutcome
}
