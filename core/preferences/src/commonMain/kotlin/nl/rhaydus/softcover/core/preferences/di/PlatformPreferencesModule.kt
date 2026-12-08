package nl.rhaydus.softcover.core.preferences.di

import org.koin.core.module.Module

/**
 * Platform-provided Koin bindings the shared `preferencesModule` pulls in via `includes(...)`. Each
 * target supplies the pieces that cannot be shared, such as the `AppSettingsDataStore` file location.
 */
expect val platformPreferencesModule: Module
