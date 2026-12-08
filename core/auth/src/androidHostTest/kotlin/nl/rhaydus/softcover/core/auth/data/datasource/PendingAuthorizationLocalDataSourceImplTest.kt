package nl.rhaydus.softcover.core.auth.data.datasource

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import nl.rhaydus.platform.SecureStorage
import nl.rhaydus.softcover.core.auth.data.model.PendingAuthorizationEntity
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class PendingAuthorizationLocalDataSourceImplTest {
    private lateinit var secureStorage: SecureStorage
    private lateinit var dataSource: PendingAuthorizationLocalDataSourceImpl

    private val storedValues = mutableMapOf<String, String>()

    @BeforeEach
    fun setUp() {
        storedValues.clear()
        secureStorage = mockk()

        coEvery {
            secureStorage.read(key = any())
        } answers {
            storedValues[firstArg()]
        }

        coEvery {
            secureStorage.write(
                key = any(),
                value = any(),
            )
        } answers {
            storedValues[firstArg()] = secondArg()
        }

        coEvery {
            secureStorage.delete(key = any())
        } answers {
            storedValues.remove(firstArg<String>())
        }

        dataSource = PendingAuthorizationLocalDataSourceImpl(secureStorage = secureStorage)
    }

    @Nested
    inner class Get {
        @Test
        fun `saved pending sign-in — is read back by a new instance`() = runTest {
            // ----- Arrange -----
            val pendingAuthorization = PendingAuthorizationEntity(
                state = "the-state",
                codeVerifier = "the-verifier",
                redirectUri = "softcover://oauth/callback",
            )

            dataSource.save(pendingAuthorization = pendingAuthorization)

            val restartedDataSource = PendingAuthorizationLocalDataSourceImpl(secureStorage = secureStorage)

            // ----- Act -----
            val result = restartedDataSource.get()

            // ----- Assert -----
            result shouldBe pendingAuthorization
        }

        @Test
        fun `nothing saved — returns null`() = runTest {
            // ----- Arrange -----
            storedValues.clear()

            // ----- Act -----
            val result = dataSource.get()

            // ----- Assert -----
            result.shouldBeNull()
        }

        @Test
        fun `unreadable stored value — returns null`() = runTest {
            // ----- Arrange -----
            storedValues["pending_authorization"] = "not json"

            // ----- Act -----
            val result = dataSource.get()

            // ----- Assert -----
            result.shouldBeNull()
        }

        @Test
        fun `cleared pending sign-in — returns null`() = runTest {
            // ----- Arrange -----
            val pendingAuthorization = PendingAuthorizationEntity(
                state = "the-state",
                codeVerifier = "the-verifier",
                redirectUri = "softcover://oauth/callback",
            )

            dataSource.save(pendingAuthorization = pendingAuthorization)
            dataSource.clear()

            // ----- Act -----
            val result = dataSource.get()

            // ----- Assert -----
            result.shouldBeNull()
        }
    }
}
