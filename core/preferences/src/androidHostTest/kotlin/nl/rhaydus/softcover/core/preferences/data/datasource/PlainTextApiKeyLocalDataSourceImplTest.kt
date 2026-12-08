package nl.rhaydus.softcover.core.preferences.data.datasource

import androidx.datastore.core.DataStore
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.preferences.data.datastore.AppSettingsDataStore
import nl.rhaydus.softcover.core.preferences.data.model.AppSettingsEntity
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class PlainTextApiKeyLocalDataSourceImplTest {
    private lateinit var dataStore: DataStore<AppSettingsEntity>
    private lateinit var dataSource: PlainTextApiKeyLocalDataSourceImpl

    @BeforeEach
    fun setUp() {
        dataStore = mockk(relaxed = true)

        dataSource = PlainTextApiKeyLocalDataSourceImpl(
            appSettingsDataStore = AppSettingsDataStore(store = dataStore),
        )
    }

    @Nested
    inner class Read {
        @Test
        fun `settings hold a key — returns it`() = runTest {
            // ----- Arrange -----
            every {
                dataStore.data
            } returns flowOf(AppSettingsEntity(apiKey = "plain-key"))

            // ----- Act -----
            val result = dataSource.read()

            // ----- Assert -----
            result shouldBe "plain-key"
        }

        @Test
        fun `no settings snapshot — returns an empty string`() = runTest {
            // ----- Arrange -----
            every {
                dataStore.data
            } returns emptyFlow()

            // ----- Act -----
            val result = dataSource.read()

            // ----- Assert -----
            result shouldBe ""
        }
    }

    @Nested
    inner class Clear {
        @Test
        fun `blanks the key and leaves the other settings as they were`() = runTest {
            // ----- Arrange -----
            val original = AppSettingsEntity(
                apiKey = "plain-key",
                userId = 42,
            )

            var updated: AppSettingsEntity? = null

            coEvery {
                dataStore.updateData(any())
            } coAnswers {
                val updater = firstArg<suspend (AppSettingsEntity) -> AppSettingsEntity>()

                val result = updater(original)
                updated = result

                result
            }

            // ----- Act -----
            dataSource.clear()

            // ----- Assert -----
            updated shouldBe original.copy(apiKey = "")
        }
    }
}
