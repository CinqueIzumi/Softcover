package nl.rhaydus.softcover.core.domain.account

interface LogOutAndDeleteUseCase {
    suspend operator fun invoke(): Result<Unit>
}
