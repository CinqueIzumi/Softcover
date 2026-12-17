package nl.rhaydus.softcover.core.database.di

import androidx.room.Room
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.core.database.PrivateRecordDatabase
import nl.rhaydus.softcover.core.database.SoftcoverDatabase
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask

actual val platformDatabaseModule: Module = module {
    single<SoftcoverDatabase> {
        SoftcoverDatabase.build(
            builder = Room.databaseBuilder(
                name = "${documentsDirectory()}/books.db",
            ),
            queryContext = get<AppDispatchers>().io,
        )
    }

    single<PrivateRecordDatabase> {
        val directory = documentsDirectory()

        PrivateRecordDatabase.build(
            builder = Room.databaseBuilder(
                name = "$directory/${PrivateRecordDatabase.DATABASE_FILE_NAME}",
            ),
            queryContext = get<AppDispatchers>().io,
            legacyDatabasePath = "$directory/books.db",
        )
    }
}

private fun documentsDirectory(): String = NSSearchPathForDirectoriesInDomains(
    directory = NSDocumentDirectory,
    domainMask = NSUserDomainMask,
    expandTilde = true,
).first() as String
