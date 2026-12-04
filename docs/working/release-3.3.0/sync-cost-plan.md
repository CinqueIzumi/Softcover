# Sync cost and large-account safety: approved plan

Branch `chore/sync-cost-large-accounts` (local, based on `427-local-diagnostic-log`), worktree
`../Softcover-sync-cost`. Approved by the user; build steps in order, no commits until accepted.

## Audit facts (measured 2026-12-03)

- Hardcover row caps are per table and apply to nested arrays: `lists` 100, `tags` 100, `list_books` 1,000,
  `books` 1,000, `taggings` 1,000, `book_series` ~1,000. `user_books` (9,459) and `editions` (4,006) showed no cap.
  `reading_journals` allows no aggregate and no unfiltered probe; it is already paged at 100.
- Room runs on `BundledSQLiteDriver`: 1,000 bound ids work, 40,000 fail (presumably 32,766), not 999.
- `reading_journals.updated_at` is filterable; it has no timezone (parse as UTC). The progress mutation does
  not return the journal id.

## Steps

1. **Paging contract** (`:core:network` `Pagination.kt`, callers in `:core:personal`, `:feature:book_detail`):
   end only on an empty page; offset advances by rows returned; a full page adding no new key throws. Drop
   `maxPages` everywhere and delete `fetchAllPages` (no production caller). `fetchAllPagesCounted` continues past a
   short page while under the total, throws on empty page or no progress. Tests: server returns fewer rows than
   asked and paging still completes; offset-ignoring server throws.
2. **Lists** (GraphQL, `:core:lists`, `:core:connectivity` `ListWriteReplay`, `:core:database`): page
   `GetUserListSignatures` and `GetUserBookLists`; move `list_books` out of `ListFragment` into a new paged
   `GetListBooks(listIds)` ordered by `list_id, id`. `CreateList` / `UpdateList` / `RemoveListBook` return metadata
   only; after a remove, store only metadata + signature (new metadata-only DAO update, `list_books` untouched).
   Tests: 150 lists and a 2,500-book list sync fully; removing from a 1,000+ list keeps the rest.
3. **Series** (`:core:book`, `GetNextBooksInSeries.graphql`): page it, add `book_id` as the last tie-break, drop
   `limit: 5000`. Test a seed whose rows sit past page one.
4. **Room chunking** (`:core:database`, `:core:book`): chunk at 500 inside the DAO transactions for
   `BookUserTagDao.clearForBooks`, `getExistingBookIds` / `getExistingEditionIds` (in `filterCacheableListBooks`)
   and `getEditionImageRefsByEditionIds` (in `cacheEditions`), via one internal helper in `:core:database`; move
   `BooksLocalDataSource`'s `SQLITE_VARIABLE_CHUNK` onto it. Tests with 40,000 ids.
   File map: `BookDao.kt` (an interface) @Query id lookups at 220-226 and 245 get chunking default wrappers
   (callers: 430-440, 450-466, 725, 836; `BooksRepositoryImpl.kt:233,253,586` via `BooksLocalDataSource.kt:349-365`,
   whose chunking and `SQLITE_VARIABLE_CHUNK` at 623 go); `BookUserTagDao.kt:25-35` `clearForBooks` in
   `replaceForBooks`. Helper: `internal` chunk-of-500 extension in `:core:database`.
5a. **Journal storage** (`:core:database`, migration 72 → 73): nullable unique `remoteId` on `progress_history`;
   new single-row `journal_sync_state` (newest `updated_at` seen, last full pass epoch millis). DAO: merge (upsert
   by `remoteId`, delete synced rows without `remoteId`, store state, one transaction) and full replace storing
   state. Data-survival test (pending rows survive) and full-chain migration test.
   File map (`core/database/src/commonMain/.../database/`): `model/ProgressHistoryEntity.kt` gets `remoteId: Long?`
   + unique index; new `model/JournalSyncStateEntity.kt` (fixed `id` 0, `newestUpdatedAtEpochMillis: Long?`,
   `lastFullPassAtEpochMillis: Long`); `SoftcoverDatabase.kt` entity list (69-108), `version = 73` (110),
   `MIGRATION_72_73` beside `MIGRATION_71_72` (1631) and in `ALL_MIGRATIONS` (1863), SQL copied from `73.json`.
   `dao/ProgressHistoryDao.kt`: `getJournalSyncState()`, `mergeSynced(entities, syncState)` (insert `REPLACE`
   resolves the `remoteId` conflict), `replaceAllSynced` takes `syncState`. Its one caller,
   `ReadingJournalHistoryRepositoryImpl.kt:35`, is rewritten in 5b, so `:core:personal` compiles again there.
   Tests: new `migration/Migration72To73Test.kt` (pattern of `Migration71To72Test`), one chain case in
   `RoomOpenSurvivesUpgradeTest.kt` (`FromVersion52`), `MergeSynced` + state cases in `ProgressHistoryDaoTest.kt`.
5b. **Journal sync** (GraphQL, `:core:personal`): `GetAllReadingJournalHistory` also selects `id`, `updated_at`;
   new `GetReadingJournalChanges` (`updated_at >= newest seen - 1 hour`, keyset paging on `updated_at, id`).
   Repository `syncReadingJournal(mode)` behind a mutex: `Auto` = full pass when no state or last full pass over
   7 days old, else changes only; `Full` = always full. Tests: merge, idempotent look-back, unlinked-row cleanup,
   7-day rule, pending rows untouched.
5c. **Triggers** (`:orchestration`, `:core:domain`, `:feature:library`, `:feature:book_detail`,
   `:feature:reading`): `RefreshLibraryUseCase` takes a journal mode; only Library's All-tab pull-to-refresh
   passes `Full`, every other caller `Auto`. Both `ReadingPaceForecastCollector`s call the `Auto` sync instead of
   the per-book refetch. Delete what goes dead: `RefreshReadingJournalHistoryUseCase`, the per-book repository and
   remote functions, `GetReadingJournalHistory.graphql`, `replaceSyncedForBook` / `deleteSyncedForBook`.
   Status (2026-12-04): 5a–5c built; tests green in every touched module. The collectors sync once, when a
   reading / featured book first appears. Left: `document-code` pass, style gates, full gate, reviewer, report.

Steps 2, 3 and 4 are disjoint after step 1 and may run as parallel agents. Verify each with the narrowest
`compileKotlinJvm` / `testAndroidHostTest`; then style gates, `:konsist:test --rerun`, and the reviewer once.

## Out of scope

Skipping just-cached ids in list hydration; a shelf freshness stamp; logout leftovers (#290's Log out); the
edition picker (`editions` uncapped).
