package nl.rhaydus.softcover.core.database

import androidx.room.RoomDatabaseConstructor

/**
 * Room generates the `actual` for this per target — `@ConstructedBy` on [PrivateRecordDatabase]
 * points at it, replacing reflection-based instantiation across Android, JVM, and iOS.
 */
@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object PrivateRecordDatabaseConstructor : RoomDatabaseConstructor<PrivateRecordDatabase> {
    override fun initialize(): PrivateRecordDatabase
}
