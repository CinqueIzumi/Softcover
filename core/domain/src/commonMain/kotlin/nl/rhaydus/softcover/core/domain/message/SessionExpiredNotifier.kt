package nl.rhaydus.softcover.core.domain.message

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Compose-free channel signalling that the stored auth token was rejected by the server (a 401),
 * so the app should prompt the user to re-authenticate without wiping local data.
 */
object SessionExpiredNotifier {
    private val _events = MutableSharedFlow<Unit>(extraBufferCapacity = 16)
    val events: Flow<Unit> = _events.asSharedFlow()

    fun notifySessionExpired() {
        _events.tryEmit(Unit)
    }
}
