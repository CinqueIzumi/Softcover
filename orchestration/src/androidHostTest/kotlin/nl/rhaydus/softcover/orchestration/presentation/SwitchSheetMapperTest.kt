package nl.rhaydus.softcover.orchestration.presentation

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import nl.rhaydus.softcover.core.component.sheet.SheetSession
import nl.rhaydus.softcover.orchestration.presentation.state.SwitchSheetState
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class SwitchSheetMapperTest {
    @Nested
    inner class ToSheetUiModel {
        @Test
        fun `online offers the sign-in and no way past the sheet`() {
            // ----- Arrange -----
            val session = SheetSession.Open<SwitchSheetState, Nothing>(model = SwitchSheetState())

            // ----- Act -----
            val result = session.toSheetUiModel().shouldNotBeNull()

            // ----- Assert -----
            result.scaffold.footer?.primary?.label shouldBe "Sign in with Hardcover"
            result.scaffold.footer?.secondary.shouldBeNull()
            result.scaffold.dismissible shouldBe false
            result.offlineNote.shouldBeNull()
        }

        @Test
        fun `offline swaps the sign-in for a pass that closes the sheet`() {
            // ----- Arrange -----
            val session = SheetSession.Open<SwitchSheetState, Nothing>(model = SwitchSheetState(offline = true))

            // ----- Act -----
            val result = session.toSheetUiModel().shouldNotBeNull()

            // ----- Assert -----
            val pass = result.scaffold.footer?.secondary.shouldNotBeNull()
            pass.label shouldBe "Continue for now"
            pass.dismissesSheet shouldBe true
            result.scaffold.footer?.primary.shouldBeNull()
            result.offlineNote.shouldNotBeNull()
        }

        @Test
        fun `offline hides an earlier sign-in error behind the offline note`() {
            // ----- Arrange -----
            val session = SheetSession.Open<SwitchSheetState, Nothing>(
                model = SwitchSheetState(
                    offline = true,
                    errorMessage = "bad",
                ),
            )

            // ----- Act -----
            val result = session.toSheetUiModel().shouldNotBeNull()

            // ----- Assert -----
            result.errorMessage.shouldBeNull()
        }

        @Test
        fun `a sign-in under way stays on screen when the connection drops`() {
            // ----- Arrange -----
            val session = SheetSession.Open<SwitchSheetState, Nothing>(
                model = SwitchSheetState(
                    offline = true,
                    isSigningIn = true,
                ),
            )

            // ----- Act -----
            val result = session.toSheetUiModel().shouldNotBeNull()

            // ----- Assert -----
            result.scaffold.busy shouldBe true
            result.scaffold.footer?.primary?.label shouldBe "Signing in…"
            result.scaffold.footer?.secondary.shouldBeNull()
            result.offlineNote.shouldBeNull()
        }

        @Test
        fun `a sign-in waiting on a browser offers a cancel instead of marking the sheet busy`() {
            // ----- Arrange -----
            val session = SheetSession.Open<SwitchSheetState, Nothing>(
                model = SwitchSheetState(
                    isSigningIn = true,
                    awaitingBrowser = true,
                ),
            )

            // ----- Act -----
            val result = session.toSheetUiModel().shouldNotBeNull()

            // ----- Assert -----
            result.scaffold.busy shouldBe false
            result.scaffold.footer?.secondary.shouldNotBeNull()
        }

        @Test
        fun `the error message is carried through while online`() {
            // ----- Arrange -----
            val session = SheetSession.Open<SwitchSheetState, Nothing>(model = SwitchSheetState(errorMessage = "bad"))

            // ----- Act -----
            val result = session.toSheetUiModel().shouldNotBeNull()

            // ----- Assert -----
            result.errorMessage shouldBe "bad"
        }

        @Test
        fun `a requested close is carried onto the scaffold`() {
            // ----- Arrange -----
            val session = SheetSession.Open<SwitchSheetState, Nothing>(
                model = SwitchSheetState(closeRequested = true),
            )

            // ----- Act -----
            val result = session.toSheetUiModel().shouldNotBeNull()

            // ----- Assert -----
            result.scaffold.closeRequested shouldBe true
        }

        @Test
        fun `a closed session has no sheet`() {
            // ----- Arrange -----
            val session: SheetSession<SwitchSheetState, Nothing> = SheetSession.Closed

            // ----- Act -----
            val result = session.toSheetUiModel()

            // ----- Assert -----
            result.shouldBeNull()
        }
    }
}
