package nl.rhaydus.softcover.core.database.di

import org.koin.core.module.Module

/**
 * Platform-provided Koin binding the shared `databaseModule` pulls in via `includes(...)`. Each
 * target supplies the one piece that cannot be shared: the [SoftcoverDatabase][nl.rhaydus.softcover.core.database.SoftcoverDatabase]
 * and [PrivateRecordDatabase][nl.rhaydus.softcover.core.database.PrivateRecordDatabase] builders,
 * whose on-disk locations (and, on Android, the `Context`) are platform-bound. The migrations,
 * bundled SQLite driver, and query context are shared via each database's `build` helper.
 */
expect val platformDatabaseModule: Module
