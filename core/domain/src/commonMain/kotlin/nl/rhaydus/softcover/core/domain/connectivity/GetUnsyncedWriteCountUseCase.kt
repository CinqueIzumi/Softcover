package nl.rhaydus.softcover.core.domain.connectivity

/**
 * Counts the local writes that have not reached Hardcover, including those that exhausted their retries.
 */
interface GetUnsyncedWriteCountUseCase {
    suspend operator fun invoke(): Result<Int>
}
