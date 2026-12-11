# #479 plan: keep Explore from running out of memory

Approved 2026-12-09. Branch `479-keep-explore-from-running-out-of-memory`, worktree `../Softcover-479`. One
lettered step per session; tick it here when it is green. Cause, measurements and the reader list are in
`docs/working/release-3.3.1/README.md` (Order row 1, `## Decisions`) on the main checkout.

## Goal

Memory does not grow with the library. A library only grows, so a fix that raises the ceiling fails again
later; the target is a reader of 40 years (about 40,000 books, years of daily progress) on a 192 MB heap.
Steps 1–7 took the screens off full `Book` lists (2,000 books: `main` dies on Explore, the branch peaks at
73 MB). Steps 8–16 remove what still grows: id sets, per-book rows, whole-table maps, unbounded paging and
the in-memory sync, and add a build rule that keeps it that way, proven by device measurements on a
40-year library.

## Now

- **State:** steps 1–11b done. The hotfix includes migration 76→77 (the `reading_journals` index).
- **Next:** the hotfix close-out: full gate, style gates, reviewer, `document-code`, then the user's device
  check.
- **Open questions:** none.
- **Verification:**
  - Green: `testAndroidHostTest` in `:feature:reading`, `:feature:explore`, `:core:book`, `:core:database`,
    plus `:konsist:test --rerun`.
  - Full gate not run yet.
- **Uncommitted:** the whole #479 branch so far, about 530 paths and nothing committed. By area:
  - **Room:** DAOs, row models and migrations in `:core:database`.
  - **Core modules:** `:core:book`, `:core:profile`, `:core:lists`, `:core:personal`, `:core:corpus`,
    `:core:network` and `:core:domain`.
  - **Features:** library, explore, reading, widget, book_detail and settings.
  - **Build rule:** Konsist DAO allowlist and rule.
  - **Other:** this plan, and the version catalog for paging.

## Decisions

- **Hotfix split (2026-12-11):** users with about 2,000 books cannot use the app today, and steps 1–7
  already stop those crashes (measured in 7 and 8a). This branch ships as a hotfix with steps 1–11b: 11b's
  test fallout is finished, with no new production code except the `reading_journals` index (migration
  76→77, which the user chose on 2026-12-11 over deferring it to #481). Release 3.3.1 keeps #477 and #478; the hotfix gets
  its own version number, asked at release time. Steps 12a–16 became #481 (`docs/working/481-plan.md`),
  which now owns the `docs/working/479-scale/` scripts.

- No held state and no query result grows with the library; ids and number rows count too.
- Bounded shapes: membership by shown ids (`IN (:ids)`), change as one number, display paged with `maxSize`, totals as a chunked fold or SQL `GROUP BY … LIMIT`, sync per remote page with an SQL prune.
- Chunked fold: keyset chunks sized in rows, not books; fixed-shape totals; Kotlin keeps the date logic; one pass per screen; re-runs conflated and debounced; runs only while observed.
- Per-day totals may grow with days read (40 years ≈ 14,600 entries), never with books; author, genre, tag and series keys go to SQL with `LIMIT`.
- Konsist rule: a DAO collection result is a `PagingSource`, has `LIMIT`, takes bounded ids, or is allowlisted with its stated bound.
- Scaling is proven by device measurement on a generated library, never by a new test module, test hooks or production bypasses.
- A step is ticked only when its allowlist entries are gone, its queries' `EXPLAIN QUERY PLAN` shows an index, and the device shows 40,000 books within 2 MB of 2,000 books, with no OOM.
- Summary tables (a migration and a backfill) only if step 16 measures the folds too slow, asked first.
- Full `Book` only for one book, the books a screen renders, or a page (`observeBooksByIds`).
- Library grid on AndroidX Paging 3 (`paging-common`, `room-paging`, `paging-compose`; approved).
- Drag-to-reorder works on the paged grid: each drop writes positions to Room; the page reloads with stable
  keys. Placeholders while dragging past loaded rows are accepted.
- The paging flow lives on the ScreenModel (cached in its scope, mapped to card models off composition),
  not on `UiState`. Confirm the Konsist checks accept it in step 5c.
- Coil is out of scope: `SoftCoverApp.kt:46` already sizes it from the heap and trims on `onTrimMemory`.
  Only the Apollo cache changes.
- Size: about +2,000 / −1,500 lines, ~60 files, 9 modules. Steps 8–16, an estimate before each step's
  mapping: about +4,000 / −2,500 lines, ~120 files, ~15 modules, no new test module.

## Steps

- [x] **1a. Explore queries** (`:core:database`, `:core:book`, `:core:lists`). New `BookDao` queries
  `observeLibraryBookIds()`, `observeBookIdsByStatuses(codes)`, `observeTopGenres(limit)` (tag counts,
  `GROUP BY`, ordered by count then lower-case name), `observeSeriesProgressRows()` (`bookId`, status,
  `seriesId`, position). `ObserveOwnedBookIdsUseCase` (`core/lists/.../usecase/ObserveOwnedBookIdsUseCase.kt:18`)
  becomes one ids-only `UNION` query. Repository and data-source methods to match. Verify `:core:database`,
  `:core:lists` `testAndroidHostTest`. Built as `BooksRepository.observeLibraryBookIds()`,
  `observeBookIdsWithStatus(Set<BookStatus>)`, `observeTopGenres(limit)`, `observeSeriesProgress()`
  (`SeriesProgress`: bookId, status, lastReadDate, `SeriesMembership`); DAO tests in `BookDaoLibrarySummaryTest`.
- [x] **1b. Explore rewire** (`:feature:explore`). Genres from `observeTopGenres(5)`; continue-series seeds
  from `observeSeriesProgress()`, settled ids from `observeBookIdsWithStatus`; hidden-series enrichment seeds
  from the first progress row's book by id (list-only books fall through to `fetchNextInSeries`). One added
  type (approved): `ObserveLibraryCopiesUseCase` narrows fetched ids to owned ids before `observeBooksByIds`,
  so a cached non-library book never replaces a fetched one; the three rail collectors use it.
  `getAllUserBooksUseCase` is gone from Explore. Heap on `LowHeap_Phone` (smoke account, 154 shelved), Explore
  open: reachable 72.8 → 52.3 MB, `Tag` 150k → 35k; the 290 live `BookFullEntity` rows belong to other tabs
  and rail caches (steps 2–6).
- [x] **2a. Lists without books** (`:core:database`, `:core:book`, `:core:lists`, `:feature:settings`).
  Built as `BookDao.observeListSummaries()` (book count = entries whose book and edition are cached, as
  `BookListWithBooks.toModel` filters) and `observeLibraryStatusCounts()` (`GROUP BY` status, list-only books
  under `NULL`); `BookListSummary` (id, name, slug, ranked, bookCount, `isOwned`) via
  `ObserveListSummariesUseCase` (`:core:lists`); `ObserveLibraryStatusCountsUseCase` (`:core:book`,
  `Map<BookStatus, Int>`, list-only books under `None`). Settings reads both; `GetAllUserBooksUseCase` and
  `GetAllUserListsUseCase` are gone from it (the latter keeps callers in later steps).
  `observeListIdsContainingBook` moved to 2b with its caller.
- [x] **2b. List chooser on summaries** (`:core:database`, `:core:lists`, `:core:presentation`, `:core:uibinding`,
  `:feature:book_detail`, `:feature:library`). Built as `BookDao.observeListEntriesForBooks(bookIds)` (chunked
  per 500 ids, combined; same cached-book-and-edition filter as `observeListSummaries`) → `ListEntryRow` /
  `ListEntry` (listId, bookId, editionId) via `ObserveListEntriesForBooksUseCase` (`:core:lists`). The chooser
  mapper takes `List<BookListSummary>` plus entries; caption counts from `bookCount`. Both `ChooseListsCollector`s
  read summaries and entries from the use cases (book detail keyed on the book id, library on the selection),
  not `state.userLists` / `state.customLists`; `inLibraryTabOrder` has a summary overload.
- [x] **2c. Book detail off full lists** (`:feature:book_detail`). Built as `BookDetailUiState.listSummaries`
  plus `listEntries` (this book's only), both written by `UserListsFlowCollector` (entries keyed on `book?.id`).
  `ChooseListsCollector`, `ownedEditionIds` and the toggle's wait (`entriesOn(listId)`, `null` once the list is
  gone) read them from state, so Room is observed once. Recommend sheet and save read `ObserveOwnedBookIdsUseCase`
  (the same shelved-or-listed set). `getAllUserListsUseCase` and `getAllUserBooksUseCase` are gone from book detail.
- [x] **2d. Widgets** (`:feature:widget`). Built as `ObserveRandomPickCandidatesUseCase` → `RandomPickCandidates`
  (list summaries, Want to Read ids, unread list entries from `BookDao.observeListEntriesByStatuses`: status Want
  to Read or no user book). The pool is an id set picked in Kotlin, not SQL, so `resolvePick`/`shufflePick` keep
  their injected `Random`; `ObserveRandomPickBookUseCase` then observes only the picked book (`observeBooksByIds`,
  or `BookDao.observeListBook` + `observeListSlug` for the shown edition). Settings, placed widgets and labels
  read `ObserveListSummariesUseCase`. `getAllUserLists` / `getWantToReadUserBooks` are gone from the widget.
- [x] **3a. Stats** (`:core:domain`, `:core:database`, `:core:book`, `:core:profile`). Built as three
  `BookDao` queries over `user_books`, surfaced through `BooksRepository`: `observeReadHistories` (`ReadHistory`:
  book id, added date, reader-edition-or-book pages by `COALESCE`, reads), `observeUserBookReviews`
  (`UserBookReview`, only rows with a review) and `observeShelvedBookIds`. Time to finish and reading-list stats
  map `ReadHistory`; written stats map the reviews plus quotes, and most-quoted filters quotes by the shelved ids.
  The quickest read (`quickestOrNull`) and the most-quoted book load their one book by id in `flatMapLatest`. All
  three use cases inject `BooksRepository`; `GetAllUserBooksUseCase` is gone from them. Covered by
  `BookDaoStatsRowsTest` and the reworked profile mapper / time-to-finish tests.
- [x] **3b. Recommender stats** (`:core:domain`, `:core:database`, `:core:book`, `:core:lists`, `:core:profile`).
  Built as a wider `ReadHistory` (status, rating, last read date, newest did-not-finish journal as `stoppedAt`;
  finish date shared with `UserBook` through `UserBookReadDates.kt`), `ListEntry.addedAt` and
  `BookDao.observeListEntries(listId)` behind `ListsRepository`. `readInRange` gains a `ReadHistory` overload;
  standings and recommenders-in-range map histories (`toRecommenderRecord(shelf)`). The recommender page loads
  its picks with `observeBooksByIds`; longest waiting maps histories and the owned list's entries to
  `WaitingCandidates` (`WaitingSince` ids), then loads only those books. All four use cases inject
  `BooksRepository`; `GetAllUserBooksUseCase` / `GetAllUserListsUseCase` are gone from them. Covered by
  `BookDaoStatsRowsTest` (stop journal), `BookDaoLibrarySummaryTest` (list entries) and the reworked profile tests.
- [x] **4. Sync snapshot** (`:core:database`, `:core:book`). Built as `BookDao.getBooksByUserBookIds`
  (`books` joined to `user_books` on user-book id, chunked by `chunkedForSqlite`) behind
  `BooksLocalDataSource.getBooksByUserBookIds`; `preserveSyncedWrites` loads only the synced books. Sync and
  repository tests mock it through `stubLocalBooks`, which answers only the ids asked; `BookDaoLargeIdSetTest`
  covers the lookup. `allUserBooks` keeps `BooksRepositoryImpl.books` until step 6.
- [x] **5a. Library queries** (`:core:database`, `:core:book`, `:core:lists`, Paging dependency). A
  `LibraryShelfQuery` builder (`RoomRawQuery`) for book shelves (All, statuses) and list tabs: tab membership,
  search on title and author, tag include/exclude via `EXISTS`, format, release year, year read, owned, rating,
  and every sort mode (manual, list order, date added). Paging sources, a count-and-pages query and a
  filter-options query per tab. Map (paths under each module's `src/commonMain/kotlin/nl/rhaydus/softcover/`):
  - Catalog `gradle/libs.versions.toml` (Room 2.7.2 at :42): add `room-paging` (Room version) and
    `paging-common`; wire into `:core:database` / `:core:book`.
  - Port to SQL, then parity-test: shelf SQL `core/book/data/datasource/BooksLocalDataSource.kt:505–598`
    (`getSortedAllUserBooks`, `getSortedBooksByStatus`, MANUAL join on `shelf_manual_order`) and
    `core/book/data/sort/SortSql.kt:33` `toOrderByFragment`; search `feature/library/presentation/state/LibraryDisplayDerivation.kt:16–33`
    (title or any author, case-insensitive); filters `state/LibraryFilters.kt:30–127` (`matchesBook`,
    `matchesEdition`: list tabs match format/owned on the edition, tags/year/rating on the parent book, year
    falls back to the edition); edition sort `sort/LibrarySort.kt:46–77` (missing `addedAt` last);
    options `state/LibraryFilterOptionsBuilder.kt:20–94`; read year `util/LibraryStats.kt:14`
    (`UserBook.finishDate`, `core/domain` `UserBookReadDates.kt`). Tables: `book_tag_cross_ref`/`tags`,
    `book_user_tags`, `book_editions`, `user_book_reads`, `list_books`, `shelf_manual_order`.
  - Add `LibraryShelfQuery` (`RoomRawQuery` builder) beside `SortSql.kt`; `BookDao` paging/count/options
    queries on `observeBooksRaw`'s observed entities (`BookDao.kt:100–117`); `BooksRepository` /
    `ListsRepository` methods. Kotlin filters stay until 5b deletes them. Verify `:core:database`, `:core:book`,
    `:core:lists` `testAndroidHostTest`.
  - Built: `LibraryShelfQuery`, `SqlStatement` and the moved `SortSql.kt` sit in `:core:database` `sort/`
    rather than `:core:book`, so the DAO owns the queries and they are tested on in-memory Room
    (`BookDaoShelfQueryTest`). Domain `BookShelf`, `ShelfQuery`, `ShelfFilters`, `ShelfStats`, `ShelfFacets`;
    `BooksRepository.observeShelfPage/Stats/Facets`, `ListsRepository.observeListPage/Stats/Facets`.
- [x] **5b. Library readers on SQL** (`:core:database`, `:core:book`, `:core:lists`, `:feature:library`). Built
  as `ShelfStatsCollector` / `ShelfFacetsCollector` (`tabStatsByTab`, `facetsByTab`) over `ShelfRequest`;
  `LibraryUiState.listSummaries`; the All shelf derived from `visibleTabs`; bulk actions on `loadBooks`.
- [x] **5c. Library state** (`:feature:library`). Remove from `LibraryUiState` `booksByTab`, `editionsByTab`,
  `bookByBookId`, `displayBooksByTab`, `displayEditionsByTab`, `bookCardsByTab`, `editionCardsByTab`,
  `addedAtByTab`, `customLists`. Per-tab paging flows on the ScreenModel, built from `shelfRequestFor`
  (`observeShelfPage` / `observeListPage`). Map (under
  `feature/library/src/commonMain/kotlin/nl/rhaydus/softcover/feature/library/presentation/`):
  - Producers to delete: `collector/AllBooksCollector`, `BooksByStatusCollector`, `BookListsCollector`
    (its missing-edition `coverUrl` fallback moves into the paging map), `DisplayListsCollector`;
    `state/DisplayInputs`, `DisplayResult`, `LibraryDisplayDerivation`, `CollectedLists`, and their tests.
  - Rewire: `collector/BookCardModelsCollector`/`Snapshot` (card mapping moves into the paging map; its
    `isRanked` reads `listSummaries`); `state/LibraryUiState` display lookups and `byId`.
  - `screen/section/BookList.kt` / `EditionList.kt` read the lists: leave them compiling on a stub and switch
    them in 5d.
  Built as `LibraryScreenScreenModel.bookPages(tabId)` / `editionPages(tabId)` (cached per tab) over
  `screenmodel/LibraryPages.kt`: the tab's `shelfRequestFor` → `ObserveShelfPageUseCase` /
  `ObserveListPageUseCase` → `cachedIn(coroutineScope)`, combined with `bookCardInputsFor` /
  `editionCardInputsFor` and mapped by `mapper/LibraryPageCardMapper.kt` into `LibraryBookCard` (card, book,
  layout, menu) and `LibraryEditionCard` (card, edition, `listBookId`, layout). `GridLayoutCollector` keeps
  `loadingCards`. `BookCardModelsCollector` and its inputs types went too, as did the in-memory sort and
  filter matchers. Stubs left for 5d: both lists draw `loadingCards`, the book menu reads `false`,
  `listBookIdByEditionId` is empty, and emptiness reads `tabStatsByTab`.
- [x] **5d. Library render** (`:feature:library`). Grid on `LazyPagingItems` with the loading cards as
  placeholders; selection, shelf swipe and rearrange keep working; `VisibleTabsCollector` :33 reads summaries.
  Built as: `LibraryScreenLayout` takes `bookPagesFor` / `editionPagesFor` (the ScreenModel's `bookPages` /
  `editionPages`); the call sites hand `BookList` / `EditionList` a `LazyPagingItems`. Keys come from
  `itemSnapshotList` (unloaded rows keyed `placeholderKey(index)`, drawn as a disabled stand-in); the event
  handler, menu (`isRead` / `isPaused`) and list-book ids resolve through a `BookCardSet` of the loaded rows.
  Rearrange drags a shadow of the snapshot without triggering loads; a drop whose prefix (shelf) or range
  (list) holds an unloaded row writes nothing. `paging-compose` added and `paging` moved 3.3.6 → 3.5.3: the
  first version with desktop and iOS builds is 3.4.0. `VisibleTabsCollector` already read summaries.
- [x] **6a. Whole-library readers deleted** (`:core:book`, `:core:lists`, `:core:database`). No caller outside
  these modules remains (grep after 5d). Map (paths under `<module>/src/commonMain/kotlin/nl/rhaydus/softcover/<module path>/`):
  - `:core:book`: `domain/usecase/GetAllUserBooksUseCase.kt` (file) and its `di/BookModule.kt` :30 import,
    :219 binding; `domain/repository/BooksRepository.kt:32` `val books`; `data/repository/BooksRepositoryImpl.kt:75`;
    `data/datasource/BooksLocalDataSource.kt:44` (interface) and :228–232 (impl `allUserBooks`). Keep
    `toModelsReusingUnchanged` (:715): eight other flows still use it. Tests: `BooksLocalDataSourceImplTest`
    :139, :159, :909–973 (the `allUserBooks` cases).
  - `:core:lists`: `domain/usecase/GetAllUserListsUseCase.kt` + its test, `di/ListsModule.kt` :19, :80;
    `ListsRepository.kt:18`, `ListsRepositoryImpl.kt:46`, `ListsLocalDataSource.kt:28` and :122–126;
    `ListsRepositoryImpl.kt:319` KDoc names `BookListWithBooks` (reword via document-code). Tests:
    `ListsLocalDataSourceImplTest` :31–75.
  - `:core:database`: `dao/BookDao.kt:379–381` `observeBookLists`, :29 import; `model/BookListWithBooks.kt`;
    `mapper/ListEntityMapper.kt:5`, :70 `BookListWithBooks.toModel()` (check `ListBookFull` stays used);
    tests `BookDaoListMetadataTest` :80, `ListEntityMapperTest` :14, :250–260, :659–960 (`BookListWithBooksToModel`).
  - Verify `:core:database`, `:core:book`, `:core:lists` `testAndroidHostTest`, then `compileKotlinJvm` for all.
  Built as mapped, plus `BookDao.observeBooks()` (whole-library `BookFullEntity`, dead after `allUserBooks`).
  The reuse-cache cases now run on `observeBooksByIds`; `BookDaoListMetadataTest` asserts through
  `observeListSummaries`, `getCachedListSignatures` and `countListBooksForBook`, so privacy is no longer
  asserted there. `module-structure.md` names `ObserveListSummariesUseCase` for `core:lists`.
- [x] **6b. Apollo cache from the heap** (`:core:network`, `:app`). Built as `internal expect fun
  platformMemoryLimitBytes()` (Android/JVM `Runtime.maxMemory()`, iOS `physicalMemory`) and
  `apolloMemoryCacheBytes` = limit / 32, capped at 10 MB (6 MB on a 192 MB heap); `onTrimMemory` launches
  `NetworkCacheCleaner.clearAll()` on `ApplicationScope`. An expect fun, not a platform Koin module: no
  binding needed. Planned as: `core/network/.../di/ApolloModule.kt`
  :20 `APOLLO_MEMORY_CACHE_BYTES` (fixed 10 MB), used :61 `MemoryCacheFactory(maxSizeBytes = …)`: size it from a
  heap limit each platform's DI provides (Android `Runtime.maxMemory()`; check how desktop/iOS modules bind
  platform values). Clear it in `app/src/main/java/nl/rhaydus/softcover/SoftCoverApp.kt:62` `onTrimMemory` next to
  the Coil clear (≥ `TRIM_MEMORY_RUNNING_LOW`), through the existing `NetworkCacheCleaner`
  (`core/domain/.../cache/NetworkCacheCleaner.kt`, `clearAll()` is suspend; bound at `ApolloModule.kt:68`).
  `:core:network` has only `commonMain`; platform values follow the `expect val platform…Module` + one
  `actual` per target pattern (`core/database/src/{commonMain,androidMain,jvmMain,iosMain}/.../di/PlatformDatabaseModule*.kt`).
  `apolloModule` is included from `PersonalModule.kt:47`, `PreferencesModule.kt:52`, `ListsModule.kt` and others.
- [x] **6c. Reading off full shelves** (`:core:domain`, `:core:book`, `:core:profile`, `:feature:reading`). The
  first step 7 dumps still held every Read and DNF `Book` (Reading 27.9 MB, 179 `BookFullEntity`). Page-credit
  inputs and Reading activity read `ReadHistory` rows; the Want to Read shelf reads
  `observeNewestWantToReadBooks(limit)`.
- [x] **6d. Profile stats on small rows** (`:core:database`, `:core:book`, `:core:profile`). Built as
  `StatsBook` (`ReadHistory` + title, year, primary authors, genres, reader-edition format and language) from
  `observeStatsBooks(statuses)`; reading stats load only the longest and lead books by id. Languages fill from
  `getUnfetchedReaderEditionIds`. Deleted the per-status `Read`/`DNF` readers and `GetSorted*`.
- [x] **7. Measure.** `LowHeap_Phone` (192 MB), the account's library cloned to 2,002 shelved books
  (scratchpad `clone.sql`). `main`: Explore dies with `OutOfMemoryError` in `BookDao.observeBooks`. Branch:
  no OOM; Java heap Reading 38, Explore peak 73, Library 49, Profile 50 MB. Against 154 books the branch
  still grows: retained +2.9 MB on Explore and +3.4 MB on Profile (`ReadHistory` + `UserBookRead` for every
  shelved book, `SeriesProgress` per series, boxed id sets), and Explore's scroll peak +19 MB (whole-library
  queries re-run on each write). Gates were green after 6d; the reviewer ran. Not finished: steps 8–16.

### Guarantee: memory independent of the library (2026-12-10)

Open per step: the consumer map from 2026-12-10 (query → data source → use case → screen) is the starting
point; re-grep each symbol before changing it. Steps 1a/1b/6c/6d added several of the queries replaced here
(`observeLibraryBookIds`, `observeSeriesProgressRows`, `observeReadHistoryRows`, `observeStatsBookRows`):
delete them when their last caller goes, with their tests.

- [x] **8a. Scale fixture and device measurement** (no module; scripts in `docs/working/479-scale/`, deleted
  with this plan). A SQL generator, in the manner of the 2,002-book clone, that grows a copy of the
  account's `books.db` into the 40-year library, deterministic: 40,000 books, ~100,000 reads (some books
  read 30 times), daily progress for 15 years (one book with 2,000 updates), 20 tags a book, 200 lists (one
  of 5,000 books), 300 series, 1,000 quotes, traits, moods, copies, deadlines on 500 books. A measure
  script for `LowHeap_Phone` (192 MB, debug build, `run-as` push) that opens Reading, Explore, Library
  (scrolled to the end and back), Profile, the Stats Atlas and a large list, and records per screen: peak
  Java heap while scrolling, retained heap from a dump, the time until stats show, and any OOM. Network off
  (airplane mode) for the run, so a sync cannot prune the seeded books. Also a 2,000-book variant. Verify:
  `main` dies on Explore; the branch's baseline per screen is recorded in this step.
  Built: `grow.sh <n> <src.db> <out.db>` (+ `grow.sql`, ids from 1.5e9), `push.sh <db>` (airplane on,
  `run-as cp`), `measure.sh <outdir>` (offline: Reading, Library All to the end and back, "Shelf 0", Profile,
  Atlas with stats-ready seconds; then Explore online, last; then user_books count), `baseline.sh <dir>
  label:apk…`, `ui.py` (uiautomator labels). Device prep: "Shelf 0" is shown under Settings → Library tabs
  (a preference, survives pushes). Source DB and APKs in the scratchpad. The Library leg flings until the
  All shelf's oldest book (`END_TITLE`, from `baseline.sh`) shows or the app dies, with no scroll back;
  `launch` always starts offline; `oom.txt` keeps the OOM traces.
  Baselines (Java heap after GC, MB; 2k / 40k): branch Reading 23/49, Library 45/200 (40k end reached after
  12,450 flings), list 51/178, Profile 63/202, Atlas 97/188 (stats 8 s / >180 s), Explore 70/203; no screen
  died, but 40k logged 3 caught OOMs (traces lost; `oom.txt` came later). `main`: died on Library, Atlas,
  Explore at 2k and on Library, Profile, Atlas at 40k. `main`'s reconnect sync pruned 6 seeded books at 2k.
  Stats-ready budget for step 16: 10 s at 40,000 books.
- [x] **8b. The build rule** (`:konsist`). The DAO collection rule from Decisions, an `EXPLAIN QUERY PLAN`
  test helper in `:core:database` `androidHostTest`, and the allowlist: every offender from the 2026-12-10
  list, each with its stated bound. The 9 `@RawQuery` functions (`BookDao`: shelf page, stats, facets) carry no
  SQL the rule can read: each is allowlisted with its bound, and the query builder's tests assert the bound
  (`LIMIT`, or the paging source). Verify `:konsist:test --rerun`, and that a new unbounded `@Query` fails it.
  Built: `DaoQueryBounds.kt` + fixture test, `DAO_COLLECTION_ALLOWLIST` (19 bounded, 36 marked as growing
  with the library; not tagged by step, since code never cites plan steps), `QueryPlan.kt` +
  `QueryPlanTest`. There are 8 raw queries, not 9; the facet bounds get their assertions when 11a adds them.
- [x] **9a. Membership by shown ids** (`:core:database`, `:core:book`, `:core:lists`, `:feature:explore`).
  `observeLibraryBookIds` → `observeLibraryBookIdsAmong(ids)`; `ObserveOwnedBookIdsUseCase` takes the ids
  it asks about. Callers: `GetRecommendedBooksUseCase`, `GetBecauseYouReadBooksUseCase`,
  `ObserveLibraryCopiesUseCase`; `observeBookIdsByStatuses` in `GetContinueSeriesBooksUseCase` becomes the
  same per-id check. Hidden recommendations and dismissed continue-series ids as a SQL exclusion or a
  per-id check, not a held set. Check whether the remote vibe and because-you-read results overfetch to make
  up for exclusions (a rail must still fill when most results are owned).
  Built: `BookDao.observeLibraryBookIdsAmong`, `observeBookIdsByStatusesAmong`,
  `HiddenRecommendationDao.observeHiddenBookIdsAmong` (all on indexed `bookId`), threaded through the data
  sources and repositories; `ObserveOwnedBookIdsUseCase(ids)`. Recommended, because-you-read, library copies
  and continue series ask about their own candidates only. The no-arg owned and status queries stay for
  book detail and the random-pick widget (9b); the full hidden list for the hidden-suggestions screen (11b);
  the dismissed continue-series lists for seeding (10). The Konsist rule now counts only an id-named list
  parameter as a bound: 9 status-keyed queries it had passed are allowlisted, each in a later step.
  Overfetch: because-you-read fetches 36 for 12 shown, vibes cache 50 for 25; neither refills when most are owned.
- [x] **9b. Membership elsewhere** (`:feature:book_detail`, `:feature:widget`, `:core:profile`).
  `RecommendSheetCollector` and `OnSaveRecommendAction`: recommendation counts per recommender as one SQL
  `GROUP BY` over owned books. Random-pick widget: candidates as a count plus one row picked by offset, per
  list (`observeListEntriesByStatuses` goes). Written stats: most-quoted shelved book and the counts in SQL
  (`observeShelvedBookIds`, `observeUserBookReviewRows` and `QuoteDao.observeAll` leave this caller).
  Map: `feature/book_detail/.../collector/RecommendSheetCollector.kt:26-27` and
  `.../action/OnSaveRecommendAction.kt:28-32` (both feed `observeAllBookRecommendationsUseCase` +
  no-arg `observeOwnedBookIdsUseCase`); widget `ObserveRandomPickCandidatesUseCase.kt:20-22`
  (`observeBookIdsWithStatus(WantToRead)`), `ObserveRandomPickBookUseCase.kt:45` (`observeListPick`);
  `core/profile/.../ObserveWrittenStatsUseCase.kt:29-32`. DAO: `BookDao.kt:385` `observeListEntriesByStatuses`,
  `:566` `observeShelvedBookIds`, `:655` `observeUserBookReviewRows`. Knock-on deletions when the last
  caller goes: no-arg `ObserveOwnedBookIdsUseCase()` → `BooksRepository/BooksLocalDataSource.observeLibraryBookIds`
  → `BookDao.observeLibraryBookIds`; `observeBookIdsWithStatus` → `BookDao.observeBookIdsByStatuses`; their
  DAO tests (`BookDaoLibrarySummaryTest` `LibraryBookIds`/`BookIdsByStatuses` first cases) and allowlist entries.
  Built: recommendation counts as one `GROUP BY`; the widget draws from a pool (count, id sum, one row by
  offset); written stats count quotes and pick the most-quoted shelved book in SQL over an instant window.
  Review word counts still read `observeUserBookReviewRows` (the text must be parsed): they move to the
  12c fold. `observeShelvedBookIds` keeps its similar-books caller.
- [x] **9c. Because-you-read fills its rail** (`:feature:explore`). The user chose paging (2026-12-10):
  `GetBooksByGenreTag` takes an `offset`; `GetBecauseYouReadBooksUseCase` fetches further pages, excluding
  owned books with the 9a per-id check, until 12 unowned books are found or 3 pages are fetched. The genre
  cache keeps what was fetched. Vibes stay as they are: their 50 ids are Hardcover's ranking, and there are
  no further pages to fetch. Verify: a rail whose first page is all owned still shows books from page two.
  Built: pages of 36; the session cache is keyed by genre and offset (`GenrePage`), and peek reads page one.
  A short page or a failed later page stops the paging and keeps what came before.
- [x] **10. Continue series in SQL** (`:core:database`, `:core:book`, `:feature:explore`). One row per
  series: max read position, latest `lastReadDate`, any DNF, the dismissed floor, `amountOfBooks`; ordered by
  recency, `LIMIT` the rail's seed count. `EnrichDismissedContinueSeriesMetadataUseCase` reads one book of
  one series by id. `observeSeriesProgressRows` goes.
  Built: `observeContinueSeriesSeeds` with a seed limit of 20 (the rail had none before). Dismissed books
  and series are checked per suggested id. Enrichment reads `LIMIT`ed rows missing metadata and one shelved
  book per series. `SeriesProgress`, `observeSeriesProgress`, `dismissedContinueSeriesIds` and
  `observeDismissedSeriesIds` are gone.
- [x] **11a. Paging that forgets** (`:core:database`, `:feature:library`). `libraryPagingConfig` gets a
  `maxSize`; drag-to-reorder still works across a dropped page. User tags and deadlines ride on the paged
  shelf item (or a query keyed by the loaded page's ids), not in `LibraryUiState` as whole-library maps.
  Library filter facets (`observeShelfTagCountsRaw`, `observeShelfUserTagCountsRaw`, `observeShelfTextsRaw`,
  `observeShelfIntsRaw`): years and formats are small, but tag and user-tag counts grow with the library's
  tag vocabulary. Read the facet sheet first; a `LIMIT` with search or "show more" changes the sheet, so ask
  before building. Verify on the device: Library scrolled to the end holds what one screen and its
  buffer hold, and the facet sheet opens at 40,000 books.
  Built: `maxSize = 300`. A drag writes only its touched range: `applyShelfManualOrderRange` reads the ids
  above the range (`bookIdPrefix`, `LIMIT` the range start) and writes that prefix plus the range. Shelf
  pages are `ShelfBook` (book, deadline, user tags by `@Relation`); list rows carry `userTags`. The deadline
  and user-tag collectors and their whole-library maps are gone. Facets unchanged: they are distinct values
  (tag vocabulary, years, formats), not books; no `LIMIT`, so no sheet change to ask about.
- [x] **11b. Lists rendered in full** (`:feature:reading`, `:feature:explore`, `:feature:widget`,
  `:core:book`). Currently reading and on hold (`getBooksByStatusAndEvents`, full `BookFullEntity` with no
  `LIMIT`): paged, or a limit and a count where the old screen shows a rail. Reading's deadlines keyed by
  the rendered ids. Hidden suggestions screen paged. Widgets read a `LIMIT` of what they show. List detail
  screens: confirm they page; page them if not.
  **Built:**
  - **Reading:** a featured book, summary counts, and paged also-reading and on-hold rows.
  - **Hidden suggestions:** paged, with loading and empty states taken from three counts.
  - **Widget:** reads its spot and position from the database.
  - **List detail:** already paged (`observeListPageUseCase`).
  - **Journal index:** the in-progress shelf now finds each book's latest event through a new
    `reading_journals (userBookId, event, actionAt)` index. That needed migration 76→77, an index-only
    schema change approved for the hotfix on 2026-12-11, tested by `Migration76To77Test` and the
    full-chain test.
  - **Not tested:** the paged-row builders, because `paging-testing` is not a dependency. Their mappers
    are tested.
  **11b remainder (done)** (all paths under `feature/reading/src/` unless noted):
  - **Compile:** `commonMain`, `mobileMain` and `jvmMain`.
    - `ReadingScreenLayoutPreviews.kt` (mobileMain) still passes `books =` and `deadlines =`. Give
      `PreviewReadingScreenLayout` books and deadlines, and build `featured`, `readingSummary` and the pages
      with `flowOf(PagingData.from(...)).collectAsLazyPagingItems()`.
    - `ReadingHeaderCopy.kt`: `List<Book>.averageProgress()` is now dead. Delete it.
    - After the JVM compile, also compile `compileAndroidMain`.
  - **Tests** (`androidHostTest/.../feature/reading/presentation/`). Rewrite these for `featured`,
    `readingSummary`, `onHoldCount`, `onHoldFoldFor(bookCount, fanBooks, folded)` and the mocked
    `observeInProgressBooksUseCase` / `observeInProgressSummaryUseCase`:
    - `collector/`: `BookCardModelsCollectorTest`, `CurrentlyReadingBooksCollectorTest`,
      `DeadlineModelsCollectorTest`, `FeaturedBookCollectorTest`, `MastheadCollectorTest`,
      `OnHoldBooksCollectorTest`, `ReadingPaceForecastCollectorTest` and `ReadingReadinessCollectorTest`.
    - `BookCardModelsCollectorTest`: keep only the pick-up-next cases.
    - Mappers: `OnHoldFoldMapperTest`, `ReadingBookCardMapperTest` (add `ShelfBook.toAlsoReadingCard`) and
      `ReadingStandInsTest`.
    - `state/ReadingScreenUiStateTest`, for `hasAlsoReading`, `hasOnHold` and `isLoadingFeatured`.
    - `action/OnToggleOnHoldFoldActionTest`.
    - Delete any `BookDeadlinesCollector` test.
    - Verify with `:feature:reading:testAndroidHostTest`.
  - **Hidden-suggestions tests** (`:core:database`, `:feature:explore`):
    - Rewrite `DismissedContinueSeriesDaoTest`, `HiddenRecommendationDaoTest`,
      `DismissedContinueSeriesLocalDataSourceImplTest`, `ExploreRepositoryImplTest` (~493, ~535),
      `DismissedSuggestionsCollectorTest` and `HiddenSuggestionsUiStateTest`.
    - Cover the count queries, the paging sources, the count-driven loading and empty states, and the three
      count use cases.
  - **`:core:book`:**
    - Fix `BooksLocalDataSourceImplTest` (removed methods).
    - New `BookDao` tests for `inProgressPagingSource`, `observeInProgressBooks`, `observeInProgressSummary`,
      `observeInProgressSpot` and `getInProgressBookIdAt`: ordering, spot and position, the summary average,
      `skip`, and `EXPLAIN QUERY PLAN` index use.
  - **Finish:**
    - Confirm the list detail screens page.
    - Run `:konsist:test --rerun`.
    - Tick 11b with a "Built:" note.
  - **For the final report** (to the user, and to `document-code` at the end):
    - The KDoc on desktop `ReadingScreenLayout` (jvmMain) still says the list is non-lazy for thumb
      stability. It is now a `LazyColumn` with a list scrollbar.
    - The on-hold fold now animates with `animateItem`, not `AnimatedVisibility`. Check the feel on the
      device.
    - The `ReadingReadinessCollector` no longer waits for the also-reading cards. The UI shows stand-ins
      until the first page arrives.
- **Steps 12a–16 moved to #481** on 2026-12-11, planned in `docs/working/481-plan.md`.
- [ ] **Hotfix close-out.** Full gate `check buildHealth`, style gates, `:konsist:test --rerun`, one reviewer
  pass over the branch, `document-code` on the changed files; then the user's device check (Medium_Phone,
  plus LowHeap_Phone on the 2k library) and acceptance; then one commit.

## Tests

- DAO tests on in-memory Room for each new query: tag `EXISTS` include/exclude, `NULL` rating and year, the
  year-read facet, list tabs with missing editions.
- Query-builder parity: filter combinations against what the current Kotlin filters return.
- Use-case tests for the rewritten seed, genre and owned-ids logic; stats parity on fixtures.
- Steps 8–16: every new query's DAO test asserts its `EXPLAIN QUERY PLAN` uses an index; keyset chunk
  queries tested across chunk boundaries (empty, exactly one chunk, one book larger than a chunk); fold
  parity against the old mappers; sync prune cases (mid-fetch creation, failed fetch, scoped refresh)
  before 14a changes code. Scaling itself is proven by the 8a device measurement, not a test.

## Risks

- SQL drifting from today's Kotlin filters (case-insensitive author search, a list edition without a
  parent book): covered by the parity fixtures.
- Shelf swipe keeps neighbouring tabs' pagers alive; each is bounded only once 11a sets `maxSize`.
- Folds drifting from today's stats: parity tests run the old mapper and the fold on the same fixtures
  until the old mapper is deleted.
- A sync rewrite (14a) that prunes a real book is data loss: the mid-fetch, failed-fetch and scoped-refresh
  cases are tests before the code changes.
- Rails thinning out once owned books are excluded per id (9a): check the overfetch before changing it.
- A device measurement on a fixture that is too kind: 8a's shape is fixed in the plan, not chosen later.
- CPU: folds still read the whole library on each change. Conflation, one pass per screen and 16's timing
  budget bound it; summary tables are the fallback.

## Out of scope

- Coil (already heap-sized and trimmed), the 3× rail overfetch and cover bitmaps (measured, not causes).
