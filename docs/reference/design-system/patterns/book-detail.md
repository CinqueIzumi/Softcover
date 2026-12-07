# Patterns — Book detail

### Book-detail tag block

- The Book lens's `Tags` section, after About: Genre, Mood, Other tags (the Hardcover Tag category) and
  Content warning, in that order, each all its tags by popularity (`taggable_counts.count`) as a
  `labelLarge` sub-label over an `ExpandableFlowRow` of read-only `Chip`s, under a bar-less `TAGS` label.
- Each row collapses to two lines (`Progressive(linesPerExpand = 2)`, collapsible); the "Show more" /
  "Show less" affordances are `ChipTone.Dashed` `Chip`s, and the height change rides
  `animateContentSize`. The expansion lives in the row, so it resets on a lens switch.
- Content-warning chips render as `ChipTone.Spoiler` and reveal in place one per tap (the inline spoiler
  reveal); revealed keys live in `BookDetailUiState.revealedTagKeys` for the screen instance.
- The edition colophon line closes the section; the section is skipped only with neither tags nor a
  colophon fact.

### Your reads

- The Yours lens, directly after the in-progress/status block and before the verdict, whenever the user book
  has at least one read (any status); hidden otherwise. Read-only: no row is tappable.
- Anatomy: a bar-less `YOUR READS` label, an optional summary line ("Read 2× · 2025, 2026", omitted while no
  read is finished), then one row per read-through, newest first, split by hairline `Divider`s. A row is a
  `titleSmall` title over a `bodySmall` `onSurfaceVariant` date line, with the rounded progress percent
  trailing.
- Row states: "Reading now" / "On hold" for the current read of a Reading / Paused book, "Finished" for a
  finished read, "Not finished" otherwise. The date line reads "start – finish", "Finished date",
  "Started date" or "No dates". A not-yet-synced read shows like any other, started today. A finished read
  shows its recorded percent as-is, which may be below 100.

### Your tags section

- The Yours lens, between the your-reads section and the review, only for a shelved book
  (`book.userBook != null`): a bar-less `YOUR TAGS` label over one flat wrapping `FlowRow` of the reader's
  own tags, spoiler-flagged ones shown plainly.
- The row ends with a `ChipTone.Dashed` chip, "Edit tags" (or "+ Add tags" with no tags yet), opening the
  tag editor sheet. Edits are optimistic and roll back on failure.

### How it read

- The Yours lens, between the verdict and Your quotes, for a book that is Reading, Paused, Read or Did not
  finish: a bar-less `HOW IT READ` label over `HowItReadBlock`. Answers are private, stay on the device and
  are wiped on sign-out.
- Collapsed, one summary line ("Variable pace, mostly character, demanding writing") with a chevron; expanded, a row
  per answered question (Pace, Plot or character, Characters, Complicated, Writing) and an "Edit" link. With
  no answers, an invitation line, "Add the pace, the characters and the writing.", opens the sheet.
- `HowItReadSheet`, hosted by `HowItReadSheetCollector` from `BookDetailUiState.howItReadDraft`: Pace, a
  Plot or character slider with Clear, the characters and the writing style. Pace and style are single
  choice, and re-tapping the chosen one clears it.
- A character chip cycles off, yes, complicated (dashed), off; the sheet's caption says so. Save with every
  answer cleared deletes the stored answers.

### How it felt

- The Yours lens, between the verdict and How it read, for a book that is Reading, Paused, Read or Did not
  finish: `HowItFeltBlock` draws its own `HOW IT FELT` title and Edit link. With nothing recorded it stays
  visible with an invitation line.
- Rows show the book's moods with an optional strength, then "Along the way": every moment sorted by position
  ("62%"). Tapping a moment row opens `MoodMomentSheet` in edit mode (Save, Delete).
- `HowItFeltSheet`, hosted by `HowItFeltSheetCollector` from `howItFeltDraft`: the nine presets, the own
  words in use and a dashed "Your own word" chip; one strength row per chosen mood, null until slid.
- After a plain progress update (never a finish, no change or a failed save, and only with Settings' "Moods
  along the way" on, which starts off) `MoodMomentSheetSlice` in `:core:progresssheet` opens "How is it
  feeling?" for one mood at that position. The same moments draw as a `MoodRibbon` under the progress bar, in
  lowercase.

### Your copy

- The last section of the Yours lens, after Your tags, for any book the reader has a copy of (Want to read
  included): a bar-less `YOUR COPY` label over `YourCopyPanel`. The data is private and stays on the device.
- Two rows: "Where you got it", then Recommended by (below). The first shows the chosen source, or "Add
  where you got it" when none is set, with the price trailing, also when no source is set. It opens the sheet.
- The sheet body lives in the feature: a `SheetRowGroup` of eight presets (Library, Bought in a bookshop,
  Bought online, Bought second-hand, Bought digital, Subscription or audio credit, Borrowed, A gift) plus a
  "Somewhere else…" input row. Picking a preset clears the typed text; typing unticks the presets.
- Under the choices a "Price paid" label holds an optional amount field beside a currency `SelectField`,
  then a caption. The currency starts at the usual currency from Settings. Tapping it swaps the sheet body
  to a searchable currency list; picking a currency, or back, returns to the choices.
- Re-tapping the chosen preset clears it; an empty choice clears the source. Save, disabled while the amount
  is invalid ("Enter a price like 14.50."), closes the sheet before the write and keeps every other copy field.

### Recommended by

- The second row of Your copy: "Recommended by" names the people ("Sam", "Sam and Mum", "Sam, Mum and Jun") with a
  chevron, the quoted note as its caption only when there is one person, or "Add who recommended it".
- It opens the feature's `RecommendSheet`: a "Find or add a person" search over `PersonRow` picks
  (most books first, then name), multi-select, with an "Add “name”" row for a typed name no one has, else
  "Add someone new". Adding swaps the body to `PersonForm` with the per-book note; Back returns.
- Names are unique ignoring case; a taken name warns under the field and disables Add.
- Save creates every person added in the sheet, picked or not, and links the picked ones in one
  transaction; Cancel discards them.

### Why you set it aside

- Only while the status is Did not finish, the status callout in the Yours lens carries a "Why you set it
  aside" detail row: the picked reasons on one line, the reader's own words under it, or "Add a reason".
- Tapping the row opens `DidNotFinishReasonSheet`, hosted by `DidNotFinishReasonSheetCollector` from
  `BookDetailUiState.didNotFinishReasonDraft`: five multi-select reason chips and an "In your own words" field.
- The reasons are private, stay on the device and are wiped on sign-out. Changing the status hides the row
  and keeps them, so they return if the book goes back to Did not finish.

### Your quotes section

- The Yours lens, between How it read and the your-tags section, only for a shelved book: a bar-less
  `YOUR QUOTES` label over the reader's quotes for this book, newest first, as `QuoteCard`s spaced
  `Spacing.sm`. Each byline reads "p. 214 · 12 Oct · Private" (page, "53%" or "1:02:03" first).
- With none, a `bodySmall` `onSurfaceVariant` line, "Quotes you save from this book show up here.", sits
  under the label. The section ends with a `ChipTone.Dashed` chip, "Add a quote", opening the quote sheet.
- A card's Delete asks first: a confirm sheet (eyebrow "Delete quote", "Delete this quote?", Delete and
  Cancel) shaped like the log-out confirm. The delete runs once the sheet has hidden.
- The first time the Yours lens shows, the book's quotes are pulled from Hardcover once; a quote saved
  offline shows at once.

### Quote sheet

- `QuoteSheet`, hosted by `QuoteSheetCollector` from `BookDetailUiState.quoteDraft`: the passage, an
  optional position under Page / Percentage / Time tabs, privacy, and the shared when-read row, which
  backdates the quote alone.
- Tabs follow the edition: a paged book offers Page then Percentage, an audiobook Time then Percentage, a
  book with no total Percentage only. A page stops at the total and a percentage at 100.
- With a position that would move the reader forward, a toggle offers "Update my progress to page 214" or
  "Update my progress to 1:02:03", or "Mark as read" on the last page. It starts on, except a "Mark as read"
  toggle while "Confirm finished books" is on. Switching that toggle on is the reader's answer, so saving
  marks the book read without asking. Saving records the quote and the progress as two separate writes,
  so one failing never loses the other.

### Tag editor sheet

- `TagEditorBottomSheet`: `SheetScaffold`, `SheetLayout.Pinned`, dismiss label "Done". Add block: four
  category chips (Genre / Mood / Tag / Content warning), a `TextField` `Pill` naming field whose Add pill
  exists only for a non-blank draft (IME Done commits too), then a category-scoped suggestion cloud of the
  reader's own tags in an `ExpandableFlowRow` (`Progressive(linesPerExpand = 3)`), ranked by usage and
  narrowed by substring, prefix matches first (`computeTagSuggestions`).
- The collection groups Genre → Mood → Tag → Content warning (others under "Other") as `Chip`s with
  `ChipTrailing.Dismiss`; a new chip rises in, tracked by `newlyAddedTagKey`. Add block and collection
  share one scroll region, never a nested scroller.

### Change edition sheet

- `EditionBottomSheetSelector`: `LazySheetScaffold` (`SheetLayout.Pinned`, `fillHeight`), primary "Track this edition"
  (enabled once a different edition is picked). `EditorialSearchField` ("Search by ISBN or publisher"), an
  "{n} EDITIONS" count, then one `BookCard` row per edition: the format as title with a format icon, a meta
  line (publisher · year · pages or duration), "ISBN …"; single choice. Owned editions carry "Owned", the
  tracked one a "Tracking now" badge.

### Shelve control

- A bar-less `SHELVE THIS BOOK` label over a `surfaceContainerLow` card of five rows: Want to read /
  Reading / Paused / Read / Did not finish. The active row fills `primary` / `onPrimary`; active Reading,
  Paused or Did not finish shows `{pct}% · p. {page}` (time-based for audiobooks), active Read the read date.
- All five rows are enabled for an off-shelf book: any of them shelves it there in one step. Reading on a
  paused book resumes it.
- Paused or Did not finish while the reading session is open asks first through the shared end-session
  sheet. "End session and pause" / "End session and mark Did not finish" stops the session, then applies
  that status; "Keep reading" leaves both as they were.
- Writes are optimistic; failure shakes the card (`Modifier.shakeOnError`) with "Couldn't save — tap to
  retry". Read plays the mark-as-read celebration. While loading, each row is masked and inert.

### Lens toggle

- A sticky `SegmentedControl` (Track) in a `stickyHeader` under the top bar: The Book (default) then
  Yours. Yours is disabled until the book has a user copy.
- The inactive lens's sections are not composed.

### Similar books

- On The Book lens between Tags and Find it: a `Section` header ("Similar books" / "If you liked this") over a
  full-bleed `BookCardRail` of byline column cards. A press pushes that book's detail onto the back stack,
  in the two-pane layout too.
- The first page loads once the book has loaded and The Book lens is up; the Yours lens costs no request.
  Stand-ins reserve the footprint meanwhile, and the section collapses when the list comes back empty or
  the request fails.
- Scrolling near the end pages in more, with a trailing progress card. Shelved books and the book's own
  series never appear, and a book shelved later drops out. The rail's `LazyListState` is hoisted above the
  lens switch, so its scroll survives it.

### Book-detail in-progress stat

- The Reading-shelf hero stat, shown for a Paused book too (its `Update` pill records progress, which
  resumes the book), though the pace forecast stays Reading-only. An "In progress" `SectionHeader` with a
  trailing `Update` pill (opens the Update progress sheet, whose "Mark as read" runs the shelve control's
  Read path), the percentage in `statHero`, a `ProgressBar` (with the ahead or behind stretch while a
  deadline runs and the book is not Paused), a `p. {x} of {y}` / `{n} pages to go` row, an
  optional pace forecast ("Finish in {x} reading days"), and the `DeadlineRow` when a deadline is set.
- A Paused book never reads as in progress. The section header reads "On hold", the counts row reads
  `{n} pages left` (`{t} left` for an audiobook), and the progress sheet it opens carries an "On hold"
  eyebrow and an "Update and resume" primary button. The `DeadlineRow` drops its status badge and
  its goal reads "On hold. Resume to get back on pace." The percentage, bar and `p. {x} of {y}` stay.
- The forecast and `DeadlineRow` reveal in place; The Book lens's Tags and Find it sections do the same.
  Voices and About reserve their footprint with masked stand-ins while loading (see "Section footprint
  reserved while loading", cross-cutting.md).
- `ReadingPaceForecast` is a `:core:personal` capability shared with Reading's featured-hero card.

### Book-detail actions menu

- The top bar holds two icons, Share and ⋮ ("More actions"). No menu item moves out into the top bar.
- The menu has three groups split by a `Divider`: Change edition, Mark / Unmark as owned and Choose
  lists; Set / Edit deadline and Clear deadline; Remove.
- The first group needs a connection, the deadline group needs the book on a shelf, and Remove needs
  both. A divider shows only between two groups that are present.
- Remove is always last and is the only row with the trash icon. Clear deadline uses `EventBusy`.
- ⋮ is disabled while the book loads and when no group would show (offline, off shelf).
- A tap on the in-progress `DeadlineRow` also opens the deadline picker, without a haptic.

### Edition colophon line

- One `bodySmall` / `onSurfaceVariant` line for the selected edition: publisher, format + release year,
  and `ISBN-13`-prefixed ISBN, joined with ` · `. Unknown parts drop; with none known the line is omitted.
- It closes the book-detail tag block; never a labelled metadata table.

### External-links strip (labeled pills)

- A bar-less `FIND IT` label over a wrapping `FlowRow` of labelled outline pills (Bookshop, Amazon, Kobo,
  OpenLibrary). The three ISBN pills search the selected edition's ISBN (`isbn13`, else `isbn10`); Kobo
  searches its title plus first author on kobo.com across every language (`fclanguages=all`), because
  Kobo cannot find print ISBNs.
- A tap dispatches `OnExternalLinkClickAction`; the screen's `Content()` collects `OpenExternalLinkEvent`
  and calls `LocalUriHandler.openUri`. No leaf composable touches `LocalUriHandler`.
- The section, label included, is omitted only when the edition has neither an ISBN nor a title.

### Verdict (rating and review)

- Rating and review are one verdict: edited together in `VerdictSheet`, shown together in the read-only
  `VerdictBlock`; never two surfaces.
- `Book.toVerdictSheetUiModel` (`:core:uibinding`) takes a `VerdictSheetContext` (`FINISHED` / `EDIT`) that
  swaps the copy and whether Delete is offered, never the anatomy.
- Tapping `VerdictBlock` (or its "Edit" link) is the only way back into the sheet, always in `EDIT`.
- A review past eight lines folds behind an in-place "Show more" / "Show less" inside the block, as on
  community review cards; that button never opens the sheet.
- An unsaved change guards the sheet against stray exits, per the [sheet host](cross-cutting.md#sheet-host).

### Verdict prompt (open-on-finish)

- `VerdictSheet` in `FINISHED` context opens from book detail and, automatically, from Reading right after
  a mark-as-read, only on a genuine `ShelfMutationOutcome.Applied` transition.
- On Reading it opens after the mark-as-read celebration settles. No Delete action. Library's bulk
  mark-as-read never raises it.
- The save is `SaveBookVerdictUseCase` (`:core:book`); each feature owns only the trigger and the hosting
  state.

### Spoiler reveal

- Whole-review gate: a review flagged as containing spoilers withholds its body behind a quiet "Show
  spoiler" text button (reveal held transiently per review id); used on community review cards.
- Inline span reveal: a spoiler run inside a visible review renders as a solid `spoilerCover` block and
  reveals in place on tap (`RichText`). The two compose but stay separate affordances.
- In the editor the same mark previews as the translucent `spoilerEditorHighlight` wash.
