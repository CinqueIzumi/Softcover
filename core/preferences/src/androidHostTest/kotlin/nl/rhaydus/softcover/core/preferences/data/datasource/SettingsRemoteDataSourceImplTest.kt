package nl.rhaydus.softcover.core.preferences.data.datasource

import com.apollographql.apollo.ApolloClient
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.GetUserIdQuery
import nl.rhaydus.softcover.core.network.helper.safeQuery
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class SettingsRemoteDataSourceImplTest {
    private lateinit var apolloClient: ApolloClient
    private lateinit var dataSource: SettingsRemoteDataSourceImpl

    @BeforeEach
    fun setUp() {
        apolloClient = mockk()

        dataSource = SettingsRemoteDataSourceImpl(
            apolloClient = apolloClient,
        )
    }

    companion object {
        @JvmStatic
        @BeforeAll
        fun mockApolloExtensions() {
            mockkStatic("nl.rhaydus.softcover.core.network.helper.ApolloExtensionsKt")
        }

        @JvmStatic
        @AfterAll
        fun unmockApolloExtensions() {
            unmockkAll()
        }
    }

    @Nested
    inner class GetUserIdFromBackend {
        @Test
        fun `returns id from first me entry when query succeeds`() = runTest {
            // ----- Arrange -----
            val expectedId = 42
            val queryData = mockk<GetUserIdQuery.Data>()

            val meEntry = GetUserIdQuery.Data.Me(
                __typename = "users",
                id = expectedId,
            )

            coEvery {
                apolloClient.safeQuery(query = any<GetUserIdQuery>())
            } returns queryData

            every {
                queryData.me
            } returns listOf(meEntry)

            // ----- Act -----
            val result = dataSource.getUserIdFromBackend()

            // ----- Assert -----
            result shouldBe expectedId
        }

        @Test
        fun `throws when me list is empty`() = runTest {
            // ----- Arrange -----
            val queryData = mockk<GetUserIdQuery.Data>()

            coEvery {
                apolloClient.safeQuery(query = any<GetUserIdQuery>())
            } returns queryData

            every {
                queryData.me
            } returns emptyList()

            // ----- Act & Assert -----
            shouldThrow<Exception> {
                dataSource.getUserIdFromBackend()
            }
        }
    }

    @Nested
    inner class GetUserIdForAccessToken {
        @Test
        fun `asks Hardcover with the given token and returns the id of the account it belongs to`() = runTest {
            // ----- Arrange -----
            val queryData = mockk<GetUserIdQuery.Data>()

            val meEntry = GetUserIdQuery.Data.Me(
                __typename = "users",
                id = 99,
            )

            coEvery {
                apolloClient.safeQuery(
                    query = any<GetUserIdQuery>(),
                    accessToken = "hc_at_unsaved",
                )
            } returns queryData

            every {
                queryData.me
            } returns listOf(meEntry)

            // ----- Act -----
            val result = dataSource.getUserIdForAccessToken(accessToken = "hc_at_unsaved")

            // ----- Assert -----
            result shouldBe 99
        }
    }
}
