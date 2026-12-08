package nl.rhaydus.softcover.orchestration.presentation

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import nl.rhaydus.softcover.core.component.sheet.SheetSession
import nl.rhaydus.softcover.core.presentation.state.ReAuthState
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ReAuthSheetMapperTest {
    @Nested
    inner class ToSheetUiModel {
        @Test
        fun `signing in marks the sheet busy`() {
            // ----- Arrange -----
            val session = SheetSession.Open<ReAuthState, ReAuthLogOut>(model = ReAuthState(isSubmitting = true))

            // ----- Act -----
            val result = session.toSheetUiModel().shouldNotBeNull()

            // ----- Assert -----
            result.scaffold.busy shouldBe true
        }

        @Test
        fun `a sign-in waiting on a browser can be cancelled instead of marking the sheet busy`() {
            // ----- Arrange -----
            val session = SheetSession.Open<ReAuthState, ReAuthLogOut>(
                model = ReAuthState(
                    isSubmitting = true,
                    awaitingBrowser = true,
                ),
            )

            // ----- Act -----
            val result = session.toSheetUiModel().shouldNotBeNull()

            // ----- Assert -----
            result.scaffold.busy shouldBe false
            result.signInCancellable shouldBe true
        }

        @Test
        fun `a browser wait left over from another sign-in does not offer a cancel`() {
            // ----- Arrange -----
            val session = SheetSession.Open<ReAuthState, ReAuthLogOut>(model = ReAuthState(awaitingBrowser = true))

            // ----- Act -----
            val result = session.toSheetUiModel().shouldNotBeNull()

            // ----- Assert -----
            result.signInCancellable shouldBe false
        }

        @Test
        fun `an idle sheet is not busy`() {
            // ----- Arrange -----
            val session = SheetSession.Open<ReAuthState, ReAuthLogOut>(model = ReAuthState())

            // ----- Act -----
            val result = session.toSheetUiModel().shouldNotBeNull()

            // ----- Assert -----
            result.scaffold.busy shouldBe false
        }

        @Test
        fun `the error message is carried through`() {
            // ----- Arrange -----
            val session = SheetSession.Open<ReAuthState, ReAuthLogOut>(model = ReAuthState(errorMessage = "bad"))

            // ----- Act -----
            val result = session.toSheetUiModel().shouldNotBeNull()

            // ----- Assert -----
            result.errorMessage shouldBe "bad"
        }

        @Test
        fun `a requested close is carried onto the scaffold`() {
            // ----- Arrange -----
            val session = SheetSession.Open<ReAuthState, ReAuthLogOut>(
                model = ReAuthState(closeRequested = true),
            )

            // ----- Act -----
            val result = session.toSheetUiModel().shouldNotBeNull()

            // ----- Assert -----
            result.scaffold.closeRequested shouldBe true
        }

        @Test
        fun `an open session without a requested close leaves the scaffold open`() {
            // ----- Arrange -----
            val session = SheetSession.Open<ReAuthState, ReAuthLogOut>(model = ReAuthState())

            // ----- Act -----
            val result = session.toSheetUiModel().shouldNotBeNull()

            // ----- Assert -----
            result.scaffold.closeRequested shouldBe false
        }

        @Test
        fun `a closed session has no sheet`() {
            // ----- Arrange -----
            val session: SheetSession<ReAuthState, ReAuthLogOut> = SheetSession.Closed

            // ----- Act -----
            val result = session.toSheetUiModel()

            // ----- Assert -----
            result.shouldBeNull()
        }
    }
}
