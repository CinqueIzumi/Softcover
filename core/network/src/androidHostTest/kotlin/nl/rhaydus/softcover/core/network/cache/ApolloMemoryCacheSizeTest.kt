package nl.rhaydus.softcover.core.network.cache

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ApolloMemoryCacheSizeTest {
    @Nested
    inner class ApolloMemoryCacheBytes {
        @Test
        fun `a low-memory heap gets a thirty-second of it`() {
            // ----- Arrange -----
            val memoryLimitBytes = 192L * MEGABYTE

            // ----- Act -----
            val result = apolloMemoryCacheBytes(memoryLimitBytes = memoryLimitBytes)

            // ----- Assert -----
            result shouldBe 6 * MEGABYTE
        }

        @Test
        fun `a large heap is capped at ten megabytes`() {
            // ----- Arrange -----
            val memoryLimitBytes = 8L * 1024 * MEGABYTE

            // ----- Act -----
            val result = apolloMemoryCacheBytes(memoryLimitBytes = memoryLimitBytes)

            // ----- Assert -----
            result shouldBe 10 * MEGABYTE
        }
    }

    private companion object {
        const val MEGABYTE = 1024 * 1024
    }
}
