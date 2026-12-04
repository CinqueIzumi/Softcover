package nl.rhaydus.softcover.core.network.helper

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.domain.exception.UnexpectedApiException
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class PaginationTest {
    @Nested
    inner class FetchAllPagesOrThrow {
        @Test
        fun `pages until an empty page and returns every row`() = runTest {
            // ----- Arrange -----
            val calls = mutableListOf<Pair<Int, Int>>()
            val rows = (1..7).map { "row$it" }
            val pages = rows.chunked(3) + listOf(emptyList())
            var callIndex = 0

            // ----- Act -----
            val result = fetchAllPagesOrThrow(
                pageSize = 3,
                key = { row: String -> row },
            ) { limit, offset ->
                calls += limit to offset
                pages[callIndex++]
            }

            // ----- Assert -----
            calls shouldBe listOf(3 to 0, 3 to 3, 3 to 6, 3 to 7)
            result shouldBe rows
        }

        @Test
        fun `completes when the server caps every page below the page size`() = runTest {
            // ----- Arrange -----
            val calls = mutableListOf<Pair<Int, Int>>()
            val rows = (1..10).map { "row$it" }

            // ----- Act -----
            val result = fetchAllPagesOrThrow(
                pageSize = 5,
                key = { row: String -> row },
            ) { limit, offset ->
                calls += limit to offset

                rows.drop(offset).take(
                    minOf(
                        limit,
                        3,
                    ),
                )
            }

            // ----- Assert -----
            calls shouldBe listOf(5 to 0, 5 to 3, 5 to 6, 5 to 9, 5 to 10)
            result shouldBe rows
        }

        @Test
        fun `returns an empty list when the first page is empty`() = runTest {
            // ----- Arrange -----
            var callCount = 0

            // ----- Act -----
            val result = fetchAllPagesOrThrow(
                pageSize = 3,
                key = { row: String -> row },
            ) { _, _ ->
                callCount++
                emptyList()
            }

            // ----- Assert -----
            callCount shouldBe 1
            result shouldBe emptyList()
        }

        @Test
        fun `returns a key repeated across pages once`() = runTest {
            // ----- Arrange -----
            val pages = listOf(listOf("a", "b"), listOf("b", "c"), emptyList())
            var callIndex = 0

            // ----- Act -----
            val result = fetchAllPagesOrThrow(
                pageSize = 2,
                key = { row: String -> row },
            ) { _, _ ->
                pages[callIndex++]
            }

            // ----- Assert -----
            result shouldBe listOf("a", "b", "c")
        }

        @Test
        fun `throws UnexpectedApiException when the server ignores the offset`() = runTest {
            // ----- Arrange -----
            val samePage = listOf("x", "y")

            // ----- Act & Assert -----
            shouldThrow<UnexpectedApiException> {
                fetchAllPagesOrThrow(
                    pageSize = 3,
                    key = { row: String -> row },
                ) { _, _ ->
                    samePage
                }
            }
        }
    }

    @Nested
    inner class FetchAllPagesCounted {
        @Test
        fun `stops once the unique rows reach the total without an extra request`() = runTest {
            // ----- Arrange -----
            val calls = mutableListOf<Pair<Int, Int>>()
            val rows = (1..6).map { "row$it" }
            val pages = rows.chunked(3)
            var callIndex = 0

            // ----- Act -----
            val result = fetchAllPagesCounted(
                pageSize = 3,
                key = { row: String -> row },
            ) { limit, offset ->
                calls += limit to offset

                CountedPage(
                    rows = pages[callIndex++],
                    total = 6,
                )
            }

            // ----- Assert -----
            calls shouldBe listOf(3 to 0, 3 to 3)
            result shouldBe rows
        }

        @Test
        fun `continues past a page the server capped below the page size`() = runTest {
            // ----- Arrange -----
            val calls = mutableListOf<Pair<Int, Int>>()
            val rows = (1..5).map { "row$it" }

            // ----- Act -----
            val result = fetchAllPagesCounted(
                pageSize = 4,
                key = { row: String -> row },
            ) { limit, offset ->
                calls += limit to offset

                CountedPage(
                    rows = rows.drop(offset).take(
                        minOf(
                            limit,
                            2,
                        ),
                    ),
                    total = 5,
                )
            }

            // ----- Assert -----
            calls shouldBe listOf(4 to 0, 4 to 2, 4 to 4)
            result shouldBe rows
        }

        @Test
        fun `fetches one more page when the total rises mid-fetch`() = runTest {
            // ----- Arrange -----
            val calls = mutableListOf<Pair<Int, Int>>()

            val pages = listOf(
                CountedPage(
                    rows = listOf("a", "b"),
                    total = 4,
                ),
                CountedPage(
                    rows = listOf("c", "d"),
                    total = 6,
                ),
                CountedPage(
                    rows = listOf("e", "f"),
                    total = 6,
                ),
            )

            var callIndex = 0

            // ----- Act -----
            val result = fetchAllPagesCounted(
                pageSize = 2,
                key = { row: String -> row },
            ) { limit, offset ->
                calls += limit to offset
                pages[callIndex++]
            }

            // ----- Assert -----
            calls shouldBe listOf(2 to 0, 2 to 2, 2 to 4)
            result shouldBe listOf("a", "b", "c", "d", "e", "f")
        }

        @Test
        fun `ends sooner when the total falls mid-fetch`() = runTest {
            // ----- Arrange -----
            val calls = mutableListOf<Pair<Int, Int>>()

            val pages = listOf(
                CountedPage(
                    rows = listOf("a", "b"),
                    total = 6,
                ),
                CountedPage(
                    rows = listOf("c", "d"),
                    total = 4,
                ),
            )

            var callIndex = 0

            // ----- Act -----
            val result = fetchAllPagesCounted(
                pageSize = 2,
                key = { row: String -> row },
            ) { limit, offset ->
                calls += limit to offset
                pages[callIndex++]
            }

            // ----- Assert -----
            calls shouldBe listOf(2 to 0, 2 to 2)
            result shouldBe listOf("a", "b", "c", "d")
        }

        @Test
        fun `returns an empty list when the first page is empty and the total is zero`() = runTest {
            // ----- Arrange -----
            val emptyPage = CountedPage(
                rows = emptyList<String>(),
                total = 0,
            )

            // ----- Act -----
            val result = fetchAllPagesCounted(
                pageSize = 2,
                key = { row: String -> row },
            ) { _, _ ->
                emptyPage
            }

            // ----- Assert -----
            result shouldBe emptyList()
        }

        @Test
        fun `throws UnexpectedApiException when an empty page leaves unique rows below the total`() = runTest {
            // ----- Arrange -----
            val pages = listOf(
                CountedPage(
                    rows = listOf("a", "b"),
                    total = 5,
                ),
                CountedPage(
                    rows = emptyList(),
                    total = 5,
                ),
            )

            var callIndex = 0

            // ----- Act & Assert -----
            shouldThrow<UnexpectedApiException> {
                fetchAllPagesCounted(
                    pageSize = 2,
                    key = { row: String -> row },
                ) { _, _ ->
                    pages[callIndex++]
                }
            }
        }

        @Test
        fun `throws UnexpectedApiException when the server ignores the offset`() = runTest {
            // ----- Arrange -----
            val samePage = CountedPage(
                rows = listOf("a"),
                total = 5,
            )

            // ----- Act & Assert -----
            shouldThrow<UnexpectedApiException> {
                fetchAllPagesCounted(
                    pageSize = 2,
                    key = { row: String -> row },
                ) { _, _ ->
                    samePage
                }
            }
        }

        @Test
        fun `counts a key repeated across pages once and returns it once`() = runTest {
            // ----- Arrange -----
            val calls = mutableListOf<Pair<Int, Int>>()

            val pages = listOf(
                CountedPage(
                    rows = listOf("a", "b"),
                    total = 3,
                ),
                CountedPage(
                    rows = listOf("b", "c"),
                    total = 3,
                ),
            )

            var callIndex = 0

            // ----- Act -----
            val result = fetchAllPagesCounted(
                pageSize = 2,
                key = { row: String -> row },
            ) { limit, offset ->
                calls += limit to offset
                pages[callIndex++]
            }

            // ----- Assert -----
            calls shouldBe listOf(2 to 0, 2 to 2)
            result shouldBe listOf("a", "b", "c")
        }
    }

    @Nested
    inner class FetchAllPagesAfter {
        @Test
        fun `passes each page's last cursor to the next request until an empty page`() = runTest {
            // ----- Arrange -----
            val rows = (1..5).toList()
            val cursors = mutableListOf<Int>()

            // ----- Act -----
            val result = fetchAllPagesAfter(
                start = 0,
                key = { row: Int -> row },
                cursorOf = { row -> row },
            ) { after ->
                cursors += after
                rows.filter { it > after }.take(2)
            }

            // ----- Assert -----
            cursors shouldBe listOf(0, 2, 4, 5)
            result shouldBe rows
        }

        @Test
        fun `returns a row repeated across pages once`() = runTest {
            // ----- Arrange -----
            val pages = listOf(listOf(1, 2), listOf(2, 3), emptyList())
            var callIndex = 0

            // ----- Act -----
            val result = fetchAllPagesAfter(
                start = 0,
                key = { row: Int -> row },
                cursorOf = { row -> row },
            ) { _ ->
                pages[callIndex++]
            }

            // ----- Assert -----
            result shouldBe listOf(1, 2, 3)
        }

        @Test
        fun `throws UnexpectedApiException when the server ignores the cursor`() = runTest {
            // ----- Arrange -----
            val samePage = listOf(1, 2)

            // ----- Act & Assert -----
            shouldThrow<UnexpectedApiException> {
                fetchAllPagesAfter(
                    start = 0,
                    key = { row: Int -> row },
                    cursorOf = { row -> row },
                ) { _ ->
                    samePage
                }
            }
        }
    }
}
