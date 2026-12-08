package nl.rhaydus.softcover.core.auth.domain.model

enum class SignInOutcome {
    SIGNED_IN,
    /** The reader came back without approving, or declined. Not an error. */
    NOT_FINISHED,
}
