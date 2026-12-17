# Architecture modernization plan

Multi-session tracker translating the `v3.3.2` audit into single-step sessions. Sized for `docs/working/architecture-modernization/README.md` (via `docs/working/ACTIVE.md`). Coordinates with `docs/working/481-plan.md` and supersedes `docs/working/domain-out-of-uistate/README.md`.

## Now

- **State:** steps `0a`, `0b` & `0c1` complete and committed (`0c1`: user-scoped `PrivateRecordDatabase` + `PrivateRecordDatabaseConstructor` without destructive fallback, v79 backfill with WAL recovery, `PrivateRecordOwnershipDao`, platform DI builders, and wipe protection in `BookDao.deleteAllLocalData()`).
- **Next:** step `0c2` in `docs/working/architecture-modernization/README.md` (rebind private DAOs to `PrivateRecordDatabase` + `userId` in `CorpusModule.kt:69,84,99,114,116,150`, `DeadlinesModule.kt:22`, `PersonalModule.kt:53`; decouple `observeLibraryRecommendationCounts`; call `claimLegacyRows(userId)`; close in `DesktopShutdown.kt:38`).
- **Open questions:** none.
- **Verification:** passed after final edit — `./gradlew :core:database:{compileKotlinJvm,compileKotlinIosSimulatorArm64,compileKotlinIosArm64,testAndroidHostTest}`, `./gradlew styleCheck :konsist:test checkFileSize :checkDocBudgets`, `:app:assembleDebug` + `Medium_Phone` (`emulator-5556`) install/launch check.
- **Uncommitted:** pre-existing `docs/working/481-plan.md` (untouched by this session).

## Target shape

- **Private records isolated:** device-only data (`:core:corpus`, `:core:deadlines`, `:core:personal` sessions) lives in a user-scoped `PrivateRecordDatabase` with no destructive migration fallback and survives `BookDao.removeAllBooks()` / re-auth logouts.
- **Split DAOs, slim projections, delta sync:** `BookDao` splits into 5 area DAOs with narrow `observedEntities`; shelf/rail cards read flat `ShelfBookRow` / `BookPreview` projections; library and list sync query Hardcover deltas via `updated_at > lastSyncedAt`.
- **Uniform TOAD + vertical slices:** `ActionScope` owns `launch` so `*Dependencies` are Koin-injected without `ScreenModel` forwarding; domain models stay off `*UiState` and map via synchronous projectors; complex screens split into vertical slice subpackages (`<Slice>Dependencies`, `<Slice>UiState`, `<Slice>Overlays`, `SliceAction`).
- **Dynamic surfaces & adaptive `commonMain` UI:** `Explore` renders `ImmutableList<FeedSectionUiModel>` from `ExploreSectionProvider`s; `Library` runs on `ShelfDescriptor` + boolean `FilterExpr` AST; `mobileMain`/`jvmMain` `*ScreenLayout` forks unify into window-size-adaptive `commonMain` layouts.
- **Clean boundaries:** `:feature:*` never imports `:core:database` or `:core:network`; `:core:identity`, `:core:deadlines`, and `:feature:lists` stay dedicated modules.

## Steps

### Phase 0 — Private data safety, lifecycle fixes & file-size gates

- [x] **0a. Lifecycle & scroll-state leaks** (`:orchestration`, `:feature:explore`, `:feature:reading`, `:konsist`). Scoped `MainActivityViewModel` launches to `viewModelScope` / `ApplicationScope`, hoisted top-level scroll/list/grid singletons in Explore and Reading layouts to saveable state, and banned `MainScope` in `ImportRulesTest`.
- [x] **0b. Extract DB migrations & widen file-size gate** (`:core:database`, `build.gradle.kts`). Extracted all 76 `MIGRATION_X_Y` objects and `ALL_MIGRATIONS` into `core/database/.../migration/MigrationXToY.kt` + `SoftcoverMigrations.ALL`, updated the 39 migration tests, and widened `fileSize.wholeModules` to all modules except `:core:database` and `:core:book`.
- [x] **0c1. `PrivateRecordDatabase` & wipe protection** (`:core:database`). Added user-scoped `PrivateRecordDatabase` + `PrivateRecordDatabaseConstructor` (no destructive fallback) with `Private*Entity`/`Private*Dao`/`PrivateRecordOwnershipDao`, registered builders in `PlatformDatabaseModule.{android,jvm,ios}.kt`, added v79 first-open backfill + WAL recovery + tests, and removed the 9 private-table deletes from `BookDao.deleteAllLocalData()`.
- [ ] **0c2. Rebind private DAOs & shutdown wiring** (`:core:corpus`, `:core:deadlines`, `:core:personal`, `:orchestration`). Rebind private DAOs from `SoftcoverDatabase` to `PrivateRecordDatabase` with `userId` scoping via `:core:identity` in `CorpusModule.kt:69,84,99,114,116,150`, `DeadlinesModule.kt:22`, and `PersonalModule.kt:53`; decouple `observeLibraryRecommendationCounts` (`RecommendersLocalDataSource.kt:53-54`, `RecommendersDao.kt:26-34`), claim legacy rows via `PrivateRecordOwnershipDao.claimLegacyRows(userId)`, close `PrivateRecordDatabase` in `orchestration/src/jvmMain/.../DesktopShutdown.kt:38`, and verify logout wipes preserve private tables.
- [ ] **0d. Decouple `book_deadlines` SQL join & drop old tables** (`:core:database`, `:core:book`, `:core:deadlines`). Replace `book_deadlines` SQL joins in `LibraryShelfQuery.kt`, `SortSql.kt`, and `ShelfBookFull.kt` with deadline `bookId` parameter binding + reactive flow combination, then drop migrated tables from `SoftcoverDatabase` in v80.

### Phase 1 — DAO split, slim projections & GraphQL delta sync

- [ ] **1a. Split `BookDao` & narrow invalidation** (`:core:database`, `:core:book`, `:core:lists`, `:core:personal`, `build.gradle.kts`). Split `BookDao` into `ShelfQueryDao`, `BookCatalogDao`, `UserBookSyncDao`, `RankedFeedDao`, and `ListDao`; drop `@Suppress("TooManyFunctions")`, narrow `@RawQuery` `observedEntities` to read tables only, and add `:core:database` to `fileSize.wholeModules`.
- [ ] **1b. Denormalized sort columns & `ShelfBookRow`** (`:core:database`, `:core:book`). Persist write-time `displayTitle`, `effectivePages`, `finishDate`, and `lastActivityAt` on shelf rows and replace `ShelfBookFull` (`BookFullEntity` `@Relation`) on paged shelves with flat `ShelfBookRow`.
- [ ] **1c. Slim discovery fragments & stateless search** (`:core:network`, `:core:book`, `:feature:explore`). Add `BookCardFragment` → `BookPreview` for transient non-Room queries (`GetBooksByGenreTag`, `GetBooksByMoodTag`, search hydration, `GetSimilarBooks`); make `SearchRemoteDataSource` stateless; wire `forceRefresh` + 24h `maxAge` into `SessionValueCache` and Explore `OnRefreshAction`.
- [ ] **1d. Server-side GraphQL delta sync** (`:core:network`, `:core:database`, `:core:book`, `:core:lists`, `:orchestration`). Store per-scope sync cursors, query `user_books` and lists via `updated_at > lastSyncedAt` plus ID-set prune checks, and dedupe same-pass hydrated IDs in `RefreshLibraryUseCaseImpl`.
- [ ] **1e. Bounded stats folds & allowlist burn-down** (`:core:profile`, `:core:database`, `:konsist`). Execute/reconcile `docs/working/481-plan.md` (`12a–15`) so `StatsAtlas` shares single-pass bounded folds and SQL `GROUP BY` queries.

### Phase 2 — `foundation/toad` upgrade & pilot

- [ ] **2a. Upgrade `foundation/toad` & `konsist-rules`** (`foundation/`, pointer bump). Add `ActionScope.launch`, synchronous `UiProjector` hooks, `SliceSpec` / `SliceAction` lenses, and Konsist rules (`assertUiStateHasNoDomainImports`, `assertCollectorsDoNotObserveState`, property caps on `*Dependencies` and `*UiState`); tag `foundation` and bump pointer.
- [ ] **2b. ID-based writes & `:feature:reading` pilot** (`:core:book`, `:feature:reading`, `build.gradle.kts`). Switch book write use cases to ID parameters (splitting `BooksRepositoryImpl`, `BooksRemoteDataSource`, and `BooksLocalDataSource` under 600 lines so `:core:book` joins `fileSize.wholeModules` — gating every module in the repo) and migrate `:feature:reading` to Koin-injected slice `Dependencies`, domain-free `UiState`, synchronous projectors, and adaptive `commonMain` layout.

### Phase 3 — Feature boundaries, slices, dynamic models & adaptive UI

- [ ] **3a. Evict `:core:database` & `:core:network` from `:feature:*`** (`:core:book`, `:core:preferences`, `:feature:{book_detail,explore,settings}`, `build.gradle.kts`). Move `UserTagVocabulary`, `BookReviews`, and search/discovery data layers into `:core:book`; move `PublishedDocument` cache to DataStore/files; ban `:feature:* → :core:{database,network}` in `checkModuleGraph`.
- [ ] **3b. `:feature:book_detail` slices & adaptive layout** (`:feature:book_detail`). Split into `hero`, `progress`, `community`, `verdict`, `quotes`, and `corpus` slices (nested `<Slice>UiState`, `<Slice>Dependencies`, `<Slice>Overlays`, `SliceAction`, dynamic lens sections, synchronous projectors) and unify `BookDetailScreenLayout` in `commonMain`.
- [ ] **3c. `:feature:explore` dynamic feed sections & adaptive layout** (`:feature:explore`). Replace static rail fields with `ImmutableList<FeedSectionUiModel>` + `ExploreSectionProvider`s, split into `feed` / `search` / `menus` slices with synchronous projectors, and unify `ExploreScreenLayout` in `commonMain`.
- [ ] **3d. `:feature:library` `ShelfDescriptor`, `FilterExpr` & adaptive layout** (`:core:domain`, `:core:database`, `:feature:library`). Replace per-tab maps with persisted `ShelfDescriptor` + boolean `FilterExpr` SQL compiler, split into `shelves` / `arrange` / `filter` / `selection` slices with synchronous projectors, and unify `LibraryScreenLayout` in `commonMain`.
- [ ] **3e. `:feature:profile` slices & adaptive layouts** (`:feature:profile`). Group `StatsAtlas` into chapter slices with synchronous projectors, remove domain models from `Profile` / `StatsAtlas` `UiState`s, and unify `commonMain` layouts.
- [ ] **3f. Remaining features, `:app` debug & `:showcase`** (`:feature:{settings,onboarding,session,scan,lists,widget}`, `:app`, `:showcase`). Migrate to Koin-injected `Dependencies`, synchronous projectors, domain-free `UiState`s, and adaptive `commonMain` layouts.

### Phase 4 — Repo-wide gates & close-out

- [ ] **4a. Enable Konsist gates & close plan** (`:konsist`, `docs/`). Enable `:konsist` gates for domain-free `*UiState`s, zero `scope.state` feedback collectors, and property caps (`<=15` on `*Dependencies`, `<=25` on `*UiState`); verify `stabilityCheck`; delete `docs/working/domain-out-of-uistate/`; update `docs/reference/architecture.md` and `module-structure.md`; run `./gradlew check buildHealth :app:checkR8KeepContract`.

## Decisions

- Keep `1 Action = 1 File` with polymorphic `execute()`, grouped inside slice subpackages on multi-workflow screens.
- Keep the strict `UseCase` boundary so `presentation` never imports throwing `Repository` interfaces.
- Keep dedicated `*Mapper.kt` files and `:core:uibinding`; eliminate Kotlin-vs-SQL rule duplication via write-time denormalized columns.
- Keep `:core:identity`, `:core:deadlines`, and `:feature:lists` as dedicated modules; ban `:feature:* → :core:{database,network}` edges.
- Never write partial `BookCardFragment` responses into Room's `books` table; Room rows always come from full `BookListFragment` payloads.
- `PrivateRecordDatabase` rows are keyed by `userId`, carry no destructive migration fallback, and survive sign-out / re-auth wipes.
- Vertical sub-slicing is gated uniformly by Konsist property caps (`<=15` on `*Dependencies`, `<=25` on `*UiState`).
