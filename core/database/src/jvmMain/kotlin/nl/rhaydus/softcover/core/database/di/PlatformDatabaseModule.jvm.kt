package nl.rhaydus.softcover.core.database.di

import androidx.room.Room
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.core.database.PrivateRecordDatabase
import nl.rhaydus.softcover.core.database.SoftcoverDatabase
import nl.rhaydus.softcover.core.domain.platform.desktopAppDataDirectory
import org.koin.core.module.Module
import org.koin.dsl.module

// Room generates the SoftcoverDatabaseConstructor and PrivateRecordDatabaseConstructor actuals for
// the JVM target via kspJvm; only the builder's on-disk location is platform-bound.
actual val platformDatabaseModule: Module = module {
    single<SoftcoverDatabase> {
        SoftcoverDatabase.build(
            builder = Room.databaseBuilder(
                name = "${desktopAppDataDirectory()}/books.db",
            ),
            queryContext = get<AppDispatchers>().io,
        )
    }

    single<PrivateRecordDatabase> {
        val dataDirectory = desktopAppDataDirectory()

        PrivateRecordDatabase.build(
            builder = Room.databaseBuilder(
                name = "$dataDirectory/${PrivateRecordDatabase.DATABASE_FILE_NAME}",
            ),
            queryContext = get<AppDispatchers>().io,
            legacyDatabasePath = "$dataDirectory/books.db",
        )
    }
}
