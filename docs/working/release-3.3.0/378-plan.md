# #378 Recommenders and their track record: approved plan

Worktree `../Softcover-378`, local branch `378-recommenders-and-their-track-record` (from
`376-moods-and-traits-against-your-rating`, not pushed). Build every step in the worktree by absolute path.
Design: artboards RecommendSheet, AddPersonSheet, Recommender, PersonSheet, AtlasPeople, BookDetail (Your copy panel) in the
[design artifact](https://claude.ai/artifact/PPu1qAjX2eN5bK3treAWFx).

## Decisions

- Book detail gets only the Your copy "Recommended by" row; no line under the byline.
- The person page is reached from the Atlas and from a People page under Settings that lists everyone.
- Atlas scope: a recommended book counts if read in the window (`readInRange`) or added in it (`dateAdded`), want to read included; "of your N books" uses the same base.
- People are edited from their page: the person form in edit mode (name, how you know them) with Remove, confirmed.
- Person page groups, in order: Still on your list (want to read, reading, paused), Read (with rating), Didn't finish; an empty group hides.
- Each person-page group shows 5 rows, then an in-place "Show more" / "Show less" like the genres chapter.
- Every person added in the sheet is created on Save, selected or not, in one transaction with the book's recommendations; Cancel discards them.
- An average shows once 3 picks are read and rated; the design footnote copy stays verbatim.
- Add a chevron trailing to the Your copy row and BookCard row, and an italic note line to the BookCard row, as the design shows.
- The People page lists people with no books too, and its "Add someone" button opens the person form without the per-book note.
- Books no longer in the library count nowhere; the all-time count only orders the sheet's people.

## Steps

- [x] 0. Design: add the person edit state with Remove, the "How you know them" line on the Recommender page,
  and the chapter 07 empty and loading states to the artifact. User signs off.
- [x] 1. Data: `recommenders(id, name, note?)` and `book_recommendations(bookId, recommenderId, note?,
  PK both, FK recommenderId CASCADE, index)`, no FK to books; migration 71→72 with SQL copied from
  `72.json`; `deleteAllLocalData` clears both, child first. Domain models; `:core:corpus` repository and
  use cases returning `Result` via `runCatchingLogged`. Tests: data survival, full chain,
  `RoomOpenSurvivesUpgradeTest`, cascade, logout wipe, repository, mappers.
- [x] 2. Components (`:core:component`): `PersonRow` (initial, name, caption, chevron or check, `isLoading`),
  `PersonForm` (name, how you know them, optional per-book note), the Your copy row caption and chevron
  trailing, BookCard chevron trailing and note line; new people icon if none fits. Gallery family entry,
  showcase live demos, stability baselines. Avatar initial mapping in `:core:uibinding`.
- [x] 3. Book detail: the row (names "Sam" / "Sam and Mum" / "Sam, Mum and Jun", note caption only with one
  person, empty "Add who recommended it") written by `YourCopySectionCollector` alone; a feature-local
  `RecommendSheet` with a `Pick | AddPerson` body like `WhereYouGotItBody`. Search filters in the mapper.
  An "Add …" row shows when no exact match. People are ordered by count, then name. The note reveals with
  an animated height and a selection tick. New sheet hosts go in their own section files, since the
  UiState and Overlays files are near 600 lines.
- [x] 4. Person page in `:feature:profile` (add `:core:corpus` dependency and `corpusModule` include):
  `RecommenderScreen(recommenderId)` with `key = "recommender-$id-$uniqueScreenKey"`. It has its own sealed
  collector type, a `:core:profile` all-time record use case, and the masthead with the record line.
  Group rows are BookCard rows. Edit opens a profile `PersonSheet`; Remove runs after the sheet hides and
  pops on the delete's success. A jvm layout too.
- [x] 5. Atlas chapter 07: a `RecommendersSection` with the "Passed along" header, a scoped description via
  `scopePhrase()`, person rows opening the page, the footnote, a loading stand-in, an empty line for this
  window and one for none yet, a `ScopeCrossfade`, and the `untilBackfilled` gate. Spending becomes
  `SpendingSection` under an `AtlasSubhead` "What you paid", and `RecommendersAndSpendingChapter` composes
  both. Want to read comes from `GetWantToReadUserBooksUseCase`, with a shared `addedOn` helper.
- [x] 5a. Save keeps deselected new people: `toPicks` / the save use case create every added person, linking only
  the selected ones. Tests.
- [x] 5b. Design, then build: a People page under Settings listing everyone (count, then name), each row
  opening the person page. Design pass in the artifact first; user signs off.
- [ ] 6. Docs (rewrite in place, trim to stay in budget: components.md and patterns.md are nearly full):
  explore-profile chapter 07 and person-tap rule, book-detail Your copy, components.md, module-structure.
  Reviewer, then `check buildHealth`.

Tests go to test-writer after each step; audit them, then run `styleCheck :konsist:test`.
