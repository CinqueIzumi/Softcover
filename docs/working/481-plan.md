# #481 plan: keep memory flat however large the library grows

Split from #479 on 2026-12-11, when #479 shipped as a hotfix with its steps 1–11b (no screen runs out of
memory at about 2,000 books on 192 MB). These are #479's steps 12a–16, numbers kept. Not started; it builds
on the #479 hotfix, so branch from wherever that lands. One lettered step per session; tick it here when it
is green.

## Goal

Memory does not grow with the library. The target is a reader of 40 years (about 40,000 books, years of
daily progress) on a 192 MB heap. Baselines from 2026-12-10, Java heap after GC in MB, 2k / 40k: Library
45/200, list 51/178, Profile 63/202, Atlas 97/188 (stats ready in 8 s / over 180 s), Explore 70/203, with
three caught OOMs at 40k. What still grows: the stats inputs (every read history, progress update and side
table), the in-memory sync, the collect-all network fetches and the pending queues.

## Decisions (carried over from #479)

- No held state and no query result grows with the library; ids and number rows count too.
- Bounded shapes: membership by shown ids (`IN (:ids)`), change as one number, display paged with `maxSize`,
  totals as a chunked fold or SQL `GROUP BY … LIMIT`, sync per remote page with an SQL prune.
- Chunked fold: keyset chunks sized in rows, not books; fixed-shape totals; Kotlin keeps the date logic, except
  that SQL range filters compute the finish and stop dates, with a parity test; one pass per screen; re-runs
  conflated and debounced; runs only while observed.
- Per-day totals may grow with days read (40 years ≈ 14,600 entries), never with books; author, genre, tag
  and series keys go to SQL with `LIMIT`.
- Konsist rule: a DAO collection result is a `PagingSource`, has `LIMIT`, takes bounded ids, or is
  allowlisted with its stated bound (`konsist/src/test/kotlin/nl/rhaydus/softcover/konsist/DaoCollectionAllowlist.kt`;
  delete each entry a step removes, or the "still needed" test fails).
- Scaling is proven by device measurement on a generated library with the `docs/working/479-scale/`
  scripts (`grow.sh`, `push.sh`, `measure.sh`, `baseline.sh` on `LowHeap_Phone`), never by a new test
  module, test hooks or production bypasses.
- A step is ticked only when its allowlist entries are gone, its queries' `EXPLAIN QUERY PLAN` shows an
  index, and the device shows 40,000 books within 2 MB of 2,000 books, with no OOM.
- Summary tables (a migration and a backfill) only if step 16 measures the folds too slow, asked first.
- Full `Book` only for one book, the books a screen renders, or a page (`observeBooksByIds`).
- Stats-ready budget: 10 s at 40,000 books (Claude's pick; the user may change it).
- Genre SQL limits follow the shown count: atlas ranking shown + one reveal step, DNF `GENRES_SHOWN`, share card 3.

## Steps

- [x] **12a. The fold.** Branch `481-keep-memory-flat` (`1650755aa`), worktree `../Softcover-481`. The
  building blocks are in `docs/reference/architecture.md` § Local Storage ("Folding the library").
- [x] **12b. Page credit and reading activity as folds** (`:core:profile`). `ObservePageCreditInputsUseCase`
  and its readers (pages read, reading history, activity and streaks, reading day, monthly and hourly pages),
  time to finish, reading-list stats, longest waiting. Accumulators keyed by day, month, hour or year only.
  Parity against today's mappers on the existing fixtures. Reading tab activity strip included.
  File map (paths under `core/profile/src/commonMain/kotlin/nl/rhaydus/softcover/core/profile/`, on the
  branch):
  - `domain/usecase/ObservePageCreditInputsUseCase.kt` (25 lines) combines `observeProgressUpdatesUseCase()`
    with `booksRepository.observeReadHistories()` into `domain/model/PageCreditInputs.kt`. Replace it with a
    fold: `booksRepository.readHistoryChunks(Read, DidNotFinish)` and `progressHistoryRepository.updateChunks()`
    merge-walked by `bookId` (both sorted by book), refolded with `refoldOnChange` over
    `observeReadHistoryChanges()` merged with `progressHistoryRepository.observeChanges()`.
  - `domain/mapper/PageAttribution.kt:17-78` `attributePages` needs only one book's updates and history at a
    time (`lastPositionOnOrBefore` per book), so it turns per book into attributed pages that feed the
    accumulators.
  - The readers, each `map` + `flowOn(appDispatchers.default)` + `distinctUntilChanged` over the inputs:
    `ObservePagesReadUseCase` → `mapper/PagesReadMapper.kt:16`, `ObserveReadingActivityUseCase` →
    `ReadingActivityMapper.kt:13`, `ObserveReadingDayUseCase` → `ReadingDayMapper.kt:18`,
    `ObserveReadingHistoryUseCase` → `ReadingHistoryMapper.kt:18`, `ObserveMonthlyPagesReadUseCase` →
    `MonthlyPagesReadMapper.kt:20`. Each mapper becomes an accumulator, or a finishing step over a keyed one.
  - `ObserveTimeToFinishUseCase.kt:25` (`ReadDurationMapper.kt:11/16`), `ObserveReadingListStatsUseCase.kt:18`
    (`ReadingListStatsMapper.kt:10`) and `ObserveLongestWaitingUseCase.kt:39` (`LongestWaitingMapper.kt:55`)
    read `observeReadHistories()` whole: fold over `readHistoryChunks` instead.
  - Callers outside the module: `feature/reading/.../ReadingScreenScreenModel.kt` (activity strip),
    `feature/profile/.../ProfileScreenScreenModel.kt`, `StatsAtlasScreenModel.kt`. Their use case signatures stay.
  - Once no caller is left, `observeReadHistories` / `observeReadHistoryRows` and
    `observeAllUpdates` (plus `ObserveProgressUpdatesUseCase`) leave, with their `DaoCollectionAllowlist`
    entries.
- [x] **12c. Library-stats sources, chunked and in SQL** (`:core:database`, `:core:book`). New
  `LibraryStatsDao`: `BooksRepository.statsBookChunks` (history chunks plus id lookups) and
  `observeStatsBookChanges`; range-filtered `observeTopAuthors`, `observeFinishedGenreCounts`,
  `observeStoppedGenreCounts`, `observeOwnTagCounts`, `observeLongestBook`, limits set by the caller. Per-chunk
  lookups for user tags, traits, moods, copies and DNF reasons are 12a's `getByBookIds` + `observeChanges`.
  Old readers stay until 12d removes their callers.
- [ ] **12d. Library stats as folds** (`:core:profile`). Reading stats (`ReadingStatsMapper.kt`: `toReadingStats`
  :29, `rankAuthors` :163, `longestBook` :69, `toOwnTagCounts` :128, `GenreBreakdownMapper.kt`), DNF stats,
  ratings against traits, diversity, how you read, spend become `Accumulator`s over 12c's chunks; the breakdowns
  read 12c's SQL; lead books loaded by id as today. Use cases (`core/profile/.../domain/usecase/`):
  `ObserveReadingStatsUseCase`, `ObserveDidNotFinishStatsUseCase`, `ObserveRatingsAgainstTraitsUseCase`,
  `ObserveDiversityStatsUseCase`, `ObserveHowYouReadStatsUseCase`, `ObserveSpendStatsUseCase`. Sources:
  `BooksRepository.statsBookChunks` + `observeStatsBookChanges` via `refoldOnChange`; `observeTopAuthors`,
  `observeFinishedGenreCounts`/`observeStoppedGenreCounts`, `observeOwnTagCounts`, `observeLongestBook` with
  `StatsRange` and the shown limits (`OWN_TAGS_SHOWN`, `GENRES_SHOWN`, top 5 authors, top 10 genres per book).
  Diversity, how you read and spend walk progress updates per
  book as `pageCreditsByBook` does. Then `ObserveBooksWithProgress.kt`, `observeStatsBooks` /
  `observeStatsBookRows` (`BookDao.kt:774`), the stats callers of the four `ObserveAll*UseCase`, and their
  `DaoCollectionAllowlist` entries leave (check other callers first).
  **Built, gates red.** Finish: (1) konsist one-type-per-file: move the second types to their own files in
  `core/profile/.../domain/mapper/` (`StoppedBook`, `DiversityBook` + 4 demographic/representation
  accumulators and `DemographicTally`, `MoodTallies`, `MoodKey`, `PublishedBook` + Language/Decades/
  Acquisition accumulators, `TraitedBook`, `TraitTallies`, `CurrencyTally`, `BookItems`/`PeekingCursor` from
  `ZipByBook.kt`, `RankedParts` from `ObserveReadingStatsUseCase.kt`); (2) detekt: `NoNameShadowing`
  `StartedBooksReadInTest.kt:42`, line length `ReadingLifeCollectorTest.kt:139`; (3) `document-code` on the
  changed files (incl. `GenreRankingCollector` KDoc, new `GenreSlicesCollector`); (4) optional
  `GenreSlicesCollectorTest` (limit follows shown count, nothing before history loads); (5) reviewer,
  `check buildHealth`, commit proposal.
- [ ] **13. Recommenders, quotes, moods** (`:core:database`, `:core:corpus`, `:core:personal`,
  `:core:profile`, `:feature:widget`). Recommender standings and records in range as SQL per recommender
  (recommenders are people: allowlisted with that bound). Quote widget picks by count and offset. Own mood
  words as `SELECT DISTINCT … LIMIT`. Delete the dead `ObserveAllSessionsUseCase` and
  `ObserveAllMoodMomentsUseCase`.
- [ ] **14a. Sync page by page** (`:core:book`). `initializeBooks` holds every remote page, then every mapped
  `Book`, before the write. Write each page as it arrives; resolve canonical merges against Room, not across
  the whole fetch; user tags per page; mark fetched user books in SQL (a sync generation) and prune the
  unmarked, not an in-memory id list. Must keep: a book created mid-fetch is never pruned, a failed fetch
  prunes nothing, a status-scoped refresh behaves as today. Read `resolveCanonicalMerges` and
  `drainReconcileAndCache` first; the merge rules may need a step of their own.
- [ ] **14b. Every other collect-all fetch** (`:core:network`, `:core:lists`, `:core:personal`). The
  `fetchAllPages*` helpers (`core/network/.../helper/Pagination.kt`) return every page as one list. Library-
  or time-sized callers: list books (`ListsRemoteDataSource.kt:165`, all lists' books), quotes
  (`QuoteRemoteDataSource.kt:42`, :60) and reading-journal history (`ReadingJournalHistoryRemoteDataSource.kt`
  :27, :46: every journal event, grows with years). A per-page form of the helper; each caller writes per
  page. Bounded callers stay (list metadata, a series' rows in search, the user-tag vocabulary) and the
  Konsist rule allowlists collect-all calls with their bound, as for DAOs. May split into 14b/14c by module.
- [ ] **14c. Pending queues and one-shot id lists** (`:core:connectivity`, `:core:book`, `:core:profile`).
  Flush in `LIMIT`ed batches; `isNotEmpty` as `EXISTS`, the unsynced count as `COUNT`. Unfetched user books
  and reader editions fetched in keyset batches. Account wipe deletes image files in batches.
- [ ] **15. Allowlist down to stated bounds** (`:konsist`). Only entries whose bound is not the library are
  left (lists, people, the server-sized ranked rails); each says what bounds it.
- [ ] **16. Measure and finish.** No OOM at 40,000 books on 192 MB on any screen; retained heap at 2,000 and
  40,000 books within 2 MB per screen; stats ready within 10 s at 40,000 books. If the folds are too slow,
  report and ask about summary tables. Full gate, style gates, one reviewer pass over the branch,
  `document-code`; then acceptance.
