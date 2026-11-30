package nl.rhaydus.softcover.core.presentation.session

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import nl.rhaydus.softcover.core.domain.model.Book

/**
 * App-scoped single source of truth for the active reading session: the running session paired with
 * its book, and every session-control action.
 */
interface ActiveSessionController {
    val activeSession: StateFlow<ActiveSession?>

    /** False until [activeSession] has its first real value, so "not loaded yet" differs from "no session". */
    val sessionLoaded: StateFlow<Boolean>

    val outcomes: SharedFlow<SessionOutcome>

    fun start(book: Book)

    fun pause()

    fun resume()

    fun stop()

    fun updatePage(newPage: Int)

    /** Does nothing once [bookId] is no longer the active session's book. */
    fun finishBook(bookId: Int)
}
