package nl.rhaydus.softcover.core.auth.data.datasource

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import nl.rhaydus.common.AppLog
import nl.rhaydus.platform.SecureStorage
import nl.rhaydus.softcover.core.auth.data.model.PendingAuthorizationEntity

private const val PENDING_AUTHORIZATION = "pending_authorization"

internal interface PendingAuthorizationLocalDataSource {
    suspend fun get(): PendingAuthorizationEntity?

    suspend fun save(pendingAuthorization: PendingAuthorizationEntity)

    suspend fun clear()
}

internal class PendingAuthorizationLocalDataSourceImpl(
    private val secureStorage: SecureStorage,
) : PendingAuthorizationLocalDataSource {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun get(): PendingAuthorizationEntity? {
        val stored = secureStorage.read(key = PENDING_AUTHORIZATION) ?: return null

        return try {
            json.decodeFromString<PendingAuthorizationEntity>(stored)
        } catch (exception: SerializationException) {
            AppLog.e(
                exception,
                "Failed to read the pending Hardcover sign-in from secure storage",
            )

            null
        }
    }

    override suspend fun save(pendingAuthorization: PendingAuthorizationEntity) {
        secureStorage.write(
            key = PENDING_AUTHORIZATION,
            value = json.encodeToString(pendingAuthorization),
        )
    }

    override suspend fun clear() {
        secureStorage.delete(key = PENDING_AUTHORIZATION)
    }
}
