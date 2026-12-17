package nl.rhaydus.softcover.konsist

import com.lemonappdev.konsist.api.Konsist
import nl.rhaydus.konsist.FOUNDATION_PATH
import nl.rhaydus.konsist.ForbiddenImport
import nl.rhaydus.konsist.assertLowerLayersDoNotImportUpperLayer
import nl.rhaydus.konsist.assertLowerLayersDoNotUseUi
import nl.rhaydus.konsist.assertNoForbiddenImports
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ImportRulesTest {
    @Nested
    inner class Bans {
        @Test
        fun `no file uses a banned import outside its allowlist`() {
            // ----- Arrange -----
            val scope = Konsist.scopeFromProject()

            val bans = listOf(
                ForbiddenImport(
                    import = "androidx.compose.material3.Text",
                    allowedFiles = listOf("**/SoftcoverText.kt"),
                    reason = "Use SoftcoverText",
                ),
                ForbiddenImport(
                    import = "androidx.compose.material3.Button",
                    reason = "Use the RhaydusButton family",
                ),
                ForbiddenImport(
                    import = "kotlinx.datetime.Instant",
                    reason = "Use kotlin.time.Instant",
                ),
                ForbiddenImport(
                    import = "nl.rhaydus.designsystem.haptics.rememberHaptics",
                    reason = "Read LocalHaptics.current, which RhaydusTheme provides",
                ),
                ForbiddenImport(
                    import = "kotlinx.coroutines.MainScope",
                    reason = "Use viewModelScope, screenModelScope, or ApplicationScope",
                ),
            )

            // ----- Act -----
            val failure = runCatching { scope.assertNoForbiddenImports(bans) }.exceptionOrNull()

            // ----- Assert -----
            assertNull(failure?.message)
        }
    }

    @Nested
    inner class Layering {
        @Test
        fun `data and domain packages never import presentation`() {
            // ----- Arrange -----
            val scope = Konsist.scopeFromProject()

            // ----- Act -----
            val failure = runCatching { scope.assertLowerLayersDoNotImportUpperLayer() }.exceptionOrNull()

            // ----- Assert -----
            assertNull(failure?.message)
        }

        @Test
        fun `data and domain packages never present UI`() {
            // ----- Arrange -----
            val scope = Konsist.scopeFromProduction()

            // ----- Act -----
            val failure = runCatching { scope.assertLowerLayersDoNotUseUi() }.exceptionOrNull()

            // ----- Assert -----
            assertNull(failure?.message)
        }

        @Test
        fun `repositories and data sources never import use cases`() {
            // ----- Arrange -----
            val productionFiles = appProductionFiles()

            // ----- Act -----
            val violations = productionFiles
                .filter { file ->
                    val segments = file.packagee?.name.orEmpty().split('.')
                    val dataIndex = segments.indexOf("data")
                    dataIndex >= 0 && segments.drop(dataIndex + 1).any { it in setOf("repository", "datasource") }
                }
                .flatMap { file ->
                    file.imports
                        .filter { import ->
                            "usecase" in import.name.split('.') ||
                                import.name.endsWith("UseCase") ||
                                import.name.endsWith("UseCaseImpl")
                        }
                        .map { import -> "${file.projectPath}: ${import.name}" }
                }

            // ----- Assert -----
            assertEquals(
                emptyList<String>(),
                violations,
            )
        }

        @Test
        fun `domain and use cases never import database or Room types`() {
            // ----- Arrange -----
            val productionFiles = appProductionFiles()

            // ----- Act -----
            val violations = productionFiles
                .filter { file ->
                    val segments = file.packagee?.name.orEmpty().split('.')

                    "domain" in segments || "usecase" in segments || file.classes().any { cls ->
                        cls.name.endsWith("UseCase") || cls.name.endsWith("UseCaseImpl")
                    }
                }
                .flatMap { file ->
                    file.imports
                        .filter { import ->
                            import.name.startsWith("nl.rhaydus.softcover.core.database.") ||
                                import.name.startsWith("androidx.room.")
                        }
                        .map { import -> "${file.projectPath}: ${import.name}" }
                }

            // ----- Assert -----
            assertEquals(
                emptyList<String>(),
                violations,
            )
        }

        @Test
        fun `use cases never hold a Mutex`() {
            // ----- Arrange -----
            val productionFiles = appProductionFiles()

            // ----- Act -----
            val violations = productionFiles
                .filter { file ->
                    val segments = file.packagee?.name.orEmpty().split('.')

                    "usecase" in segments || file.classes().any { cls ->
                        cls.name.endsWith("UseCase") || cls.name.endsWith("UseCaseImpl")
                    }
                }
                .flatMap { file ->
                    file.imports
                        .filter { import ->
                            import.name == "kotlinx.coroutines.sync.Mutex" ||
                                (import.isWildcard && import.name == "kotlinx.coroutines.sync")
                        }
                        .map { import -> "${file.projectPath}: ${import.name}" }
                }

            // ----- Assert -----
            assertEquals(
                emptyList<String>(),
                violations,
            )
        }
    }

    private fun appProductionFiles() = Konsist.scopeFromProduction()
        .files
        .filterNot { file ->
            val path = file.path

            path.contains("/$FOUNDATION_PATH") ||
                path.contains("/smoketest/") ||
                path.contains("/src/debug/")
        }
}
