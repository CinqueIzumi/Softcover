package nl.rhaydus.softcover.core.preferences.data.datasource

import com.apollographql.apollo.ApolloClient
import nl.rhaydus.softcover.GetUserIdQuery
import nl.rhaydus.softcover.core.network.helper.safeQuery

interface SettingsRemoteDataSource {
    suspend fun getUserIdFromBackend(): Int

    suspend fun getUserIdForAccessToken(accessToken: String): Int
}

internal class SettingsRemoteDataSourceImpl(
    private val apolloClient: ApolloClient,
) : SettingsRemoteDataSource {
    override suspend fun getUserIdFromBackend(): Int = getUserId(accessToken = null)

    override suspend fun getUserIdForAccessToken(accessToken: String): Int = getUserId(accessToken = accessToken)

    private suspend fun getUserId(accessToken: String?): Int {
        val me = apolloClient
            .safeQuery(
                query = GetUserIdQuery(),
                accessToken = accessToken,
            )
            .me
            .firstOrNull()
            ?: throw RuntimeException("User could not be initialized")

        return me.id
    }
}
