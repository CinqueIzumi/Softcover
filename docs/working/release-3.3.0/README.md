# 3.3.0 pick-up plan

The 3.3.0 stats work, picked up strictly one issue at a time, in the order below, with the `pick-up-issue` skill
(own worktree, own branch). Only one worktree exists at a time.

Every branch starts from the **top of the chain**: the last finished branch, named under `## Now`. Give that
branch as the base when the skill asks for one. A branch is finished once it is committed locally and its worktree
is removed; it then becomes the new top. Finished branches reach `release/3.3.0` as stacked PRs, one per
branch, in chain order.

Done and closed: #394 (PR #393), #384 (PR #391), #383 (PR #390), and the chain #371 → #342 → #323 → #324 →
#118 → #122 → #123 → #149 → #124 → #128 → #131 → #125 → #126 → #129 → fix-lost-progress-update → #130 → #373
(PRs #401–#418, merged into `release/3.3.0`). #114 and #122 are umbrella issues.

## Now

- **State:** #378 in worktree `../Softcover-378`, local branch `378-recommenders-and-their-track-record`
  (not pushed). Steps 0–5b of `378-plan.md` built, tested and reviewed, plus the device-check fix round
  (case-insensitive unique names via `recommenderNameKey` → stored `nameKey`, schema 72 edited in place;
  duplicate warnings in the add/edit/recommend sheets). **Top of the chain:** still
  `376-moods-and-traits-against-your-rating`; `/publish-design-system` owed after #376 merges.
  Claude setup cleaned up (2026-11-30): the main conversation builds code and tests, reviewer once per
  branch; baseline and comparison in `claude-setup-baseline.md`. Global config changed outside the repo
  (backup in `~/.claude-softcover/backups/setup-cleanup-2026-11-30/`).
- **Next:** finish `claude-setup-baseline.md` § Remaining clean-up (main checkout). Then in
  `../Softcover-378`, clear Medium_Phone app data (schema 72 changed in place again),
  redeploy, and hand the device check to the user (person page, Atlas chapter 07, note field vs keyboard,
  People page and its add sheet, duplicate-name warning incl. "Émile"/"émile", edit on the person page);
  then step 6 of `378-plan.md`, whose
  docs must also cover `PersonRow`, `PersonForm`, `PersonAvatar`, `TextFieldVariant.Filled`, BookCard
  `Row.note` + `Chevron`, `YourCopyTrailing` + caption in components.md; the row and sheet in
  `patterns/book-detail.md`; the `person/` tree, person page and People page in module-structure /
  explore-profile; explore-profile's chapter 07 entry (lines 63-67, spending only).
- **Open questions:** the unsigned-off snackbar copy "Couldn't save the changes. Try again." /
  "Couldn't remove them. Try again." / "Couldn't add them. Try again.". The People subtitle stays as is
  (user, 2026-11-30). Doc budgets, which to apply: keep caps on CLAUDE.md / `## Now` /
  tracker READMEs, drop the never-grow ratchet, rules 40L → ~60L, lift `docs/reference/**` budgets, move
  this README's sync-cost follow-up to its own file.
- **Verification:** `styleCheck :konsist:test` passed in the worktree after the last edit; tests of
  `:core:domain`, `:core:database`, `:core:corpus`, `:feature:book_detail`, `:feature:profile` passed.
- **Uncommitted:** main checkout is on `chore/lower-context-budget` (two local commits on top of #376: context
  budget 150k → 100k in `.claude/rhaydus.json`, and the foundation pointer at `42a8860` on foundation branch
  `chore/token-lean-agents`, which drops the docs-first hook; not pushed, foundation commit untagged, push it
  first; stack the branch after #376); plus the setup clean-up commit (with these tracker docs)
  on foundation `6c6fdb8`, both unpushed. Worktree (~259 paths): data layer
  (`core/database` schema 72, `core/corpus`, `core/domain`), components (`core/component`,
  `core/designsystem`, `core/uibinding`, `showcase`), `feature/book_detail`, `core/profile`,
  `feature/profile` (person page, Atlas chapter 07, People page), `feature/settings`,
  `core/presentation`, `orchestration`, stability baselines, `docs/reference/module-structure.md`, tests;
  nothing committed; the Spending Chapter→Section renames are staged (`git mv`).

## Order

Every dependency is satisfied by an earlier row, so each row branches from the top of the chain.

- [x] #124 Reading seasons: pages by month
- [x] #128 Full genre breakdown behind the top 5
- [x] #131 Time-of-day reading heatmap
- [x] #125 Author top-list
- [x] #126 Format split
- [x] #129 Full-year reading contribution graph
- [x] #130 Streak calendar heatmap (reuses #129's day-detail sheet)
- [x] #373 Time to finish (builds the shared read-duration model)
- [x] #127 Records tile (reuses #373's model)
- [x] #374 Reviews and quotes
- [x] #375 Your own tags (tapping a tag opens #149's filtered library)
- [x] Widgets show the edition title, not the book title, so they match the language quotes are saved in
- [x] Sort the lists in the select-list sheet
- [x] #372 Books you didn't finish (changes the pages-read definition behind #124)
- [x] #426 Mark a book Did not finish
- [x] #380 Your reading list over time
- [x] Widget images travel inside the update, not through a content provider (`widget-bitmap-images`); no
  issue
- [x] #132 Diversity and representation (chapter 08, from the reader's own How it read answers)
- [x] #119 Acquisition source: where I got it (corpus field)
- [x] #134 Publication and provenance (needs #119)
- [x] #377 Price paid (#119's panel row, spend stats on #123)
- [x] #379 Reason for not finishing (#118's panel, a breakdown in #372's section)
- [x] #117 Moods, book and chapter (corpus field)
- [x] #133 "How you read" (needs #117, #118)
- [x] #376 Moods and traits against your rating (needs #133)
- [ ] #378 Recommenders and their track record (corpus field plus Atlas section)
- [ ] #430 Ask before a progress update marks a book read
- [ ] #427 Keep a local diagnostic log the reader can share
- [ ] #428 Fold the Paused books away on the Reading screen
- [ ] #429 Show ahead or behind schedule on the progress bar
- [ ] #298 Monthly wrapped image (shows the finished chart sections, so last)

## Parked

Not stats work, so not in the order: #121 corpus export / import (after the last corpus field, so the format
covers all of them), #290, #330, #343, #346, #381, #387, #388, #95.

## Follow-up: currency sheets match the design

- [ ] The currency pickers (the Where you got it sheet's currency step and Settings' usual currency page,
  from #377) do not match the design's Currency artboard, namely the size of their text. Compare them row
  by row and bring them in line. No issue yet; local backlog until the user says otherwise.

## Follow-up: Kobo library search

- [ ] Searching the Kobo library seems to have become quite bad. Investigate how its results are found and
  ranked before deciding on a fix. No issue yet; local backlog until the user says otherwise.

## Follow-up: bottom-bar clearance

- [ ] Every scrollable screen ends its content clear of the bottom bar (book detail's last tile sits against
  it today, inviting misclicks). Only Explore, Library, Reading and Settings read `rememberBottomBarPadding()`;
  book detail, Profile, the Stats Atlas and Lists do not. Fix them and add a reference rule (and a gate if
  one fits) so new screens cannot miss it. No issue yet; local backlog until the user says otherwise.

## Follow-up: one-time backfill flags

- [ ] Replace the one-time settings flags that widen the start-up refresh (`readThroughsBackfilled`,
  `readDatesBackfilled`, `authorDemographicsBackfilled`, `authorRolesBackfilled` in
  `RefreshLibraryOnStartUseCase`) with on-open checks over row-level "fetched" markers, as #134's edition
  language does. No issue yet; local backlog until the user says otherwise.

## Follow-up: a calmer Atlas

- [ ] The Stats Atlas is very long and dense (text, colours and elements on every chapter). Make it easier to
  move through (quicker chapter navigation) and trim it so each chapter leads with less. Needs a design pass
  first. No issue yet; local backlog.

## Follow-up: large-account safety

- [ ] Audit every 3.3.0 branch for large libraries: Room `IN (:ids)` queries fed an unbounded list break past
  the framework SQLite's 999-parameter limit on API 26–30 (`getEditionIdsWithoutFetchedLanguage` gets every reader edition
  id from #134's fill); chunk them, and test each with 1,000+ ids. Remote too: every Hardcover list query
  the stats rely on (user books, journal, lists, editions, tags, reviews, quotes) must page until a short
  page, since Hardcover caps rows per response and a cut-off fetch leaves Room silently incomplete; test each
  with more rows than the cap. No issue yet; local backlog.

## Follow-up: sync cost

- [ ] File one issue for incremental sync. **Only on the user's explicit go-ahead; not before.** First re-audit
  every cache and refresh trigger against the code at that time, since the findings below date from 2026-10-27
  (at #131) and the issue must reflect the then-current state.
  - The whole progress journal (`GetAllReadingJournalHistory`, 100 per page at Hardcover's row cap, up to
    50,000 rows) is refetched
    and replaces every synced row on each non-list library refresh: every cold start, Reading and Library
    pull-to-refresh, the library-visibility settings save and the Profile stats refresh. No freshness stamp.
    The pages-read stats (#124, #131, #129, #130, #372) all build on it, and histories are large by default.
  - A full library refresh (All tab pull-to-refresh, settings save) refetches every user book in pages of 50,
    plus every book and edition of each changed list, forced to network. `user_books` has no freshness stamp.
  - Book detail refetches the book's journal and user tags on every open; the tag vocabulary on each
    first tag-editor open.
  - `GetUserBookLists` does not paginate `list_books`, so a very large list can come back cut off.
  - Logout leaves search history, tag vocabulary, `published_documents`, Coil caches and Explore's session
    caches behind; iOS writes persisted covers but never reads them.
  - Direction: an incremental "since last sync" journal fetch with a periodic full pass to catch remote
    edits and deletions, and a last-refreshed stamp for the shelf.

## Follow-up: Claude setup

- [ ] After the next few issues, compare token use with [claude-setup-baseline.md](claude-setup-baseline.md).

## Decisions

- One issue at a time, branched from the top of the chain; no parallel worktrees, no waves.
- A migration takes the next free version on the chain; there is no migration slot.
- Pages read credit logged progress, a Read book's remainder on its finish date and a Did not finish book's pages up to its stop point on its stop date.
- Copy, titles and chapter numbers follow the design as if every 3.3.0 issue had shipped (Atlas chapters keep the design's numbers).
- An issue that needs a design builds from its existing one in the [design artifact](https://claude.ai/artifact/PPu1qAjX2eN5bK3treAWFx#page-dcb81aee8d83).
