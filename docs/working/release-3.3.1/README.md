# 3.3.1 pick-up plan

The 3.3.1 milestone ("Fresh picks"): three Explore issues, picked up strictly one at a time, in the order
below, with the `pick-up-issue` skill (own worktree, own branch). Only one worktree exists at a time.

Every branch starts from the **top of the chain**: the last finished branch, named under `## Now`. Give that branch as the base when the skill asks for one. A branch is
finished once it is committed locally and its worktree is removed; it then becomes the new top. Finished
branches reach `release/3.3.1` as stacked PRs, one per branch, in chain
order.

## Now

- **State:** #478 reviewed; the review fixes are committed as `206596723` on
  `478-show-picks-for-you-and-recent-reads` (Recommendations wait for Top Picks to load, per-vibe stand-in
  header, restored KDoc), not device-checked. Release prep is done but uncommitted on local branch
  `chore/release-3.3.1` (fast-forwarded to `206596723`): README, `CHANGELOG.md` "3.3.1: Fresh picks", version
  3.3.1 / build 45 on all platforms, `scripts/roadmap/header.md` what-shipped line.
  **Top of the chain:** `chore/release-3.3.1`.
- **Next:** once the user says to, close milestone 3.3.1 (#40) with
  `gh api -X PATCH repos/{owner}/{repo}/milestones/40 -f state=closed`, then
  `python3 scripts/roadmap/generate_roadmap.py --write` and `--check`, then propose the release-prep commit.
  After that: stacked PRs per branch in chain order into `release/3.3.1`, merge it, and after the tag check the
  R8 release smoke job, the `Softcover-v3.3.1-mapping.txt` release asset and the Play Console mapping.
- **Open questions:** the user holds the milestone close for now; ask before closing it.
- **Verification:** `check buildHealth` and `:konsist:test --rerun` green on `206596723`; close-out gate
  `styleCheck :konsist:test --rerun` green on the release branch working tree;
  `extract_release_notes.py 3.3.1` passes.
- **Uncommitted:** release prep (README, CHANGELOG, app/desktop/iOS version files, roadmap header) and this
  tracker (staged by the user). Out of repo: the user still revokes the softcover_google PAT. Emulator
  Medium_Phone runs the #478 build at schema 79; an older-schema build wipes its books.db.

## Order

- [x] #479 Keep Explore from running out of memory on low-memory devices. Committed `99078c3a8` on
  `479-keep-explore-from-running-out-of-memory`; the follow-up is #481 (3.3.2).
- [x] #477 Generate a reader's vibes when Hardcover has none yet. Committed `c42c55af0` on
  `477-generate-vibes-when-missing`.
- [x] #478 Show picks for you next to picks from recent reads on Explore. Committed `1f03ba1f1` and review
  fixes `206596723` on `478-show-picks-for-you-and-recent-reads`.
- [ ] Release 3.3.1 with the `release` skill (version name, build number, changelog, roadmap header), then
  merge `release/3.3.1`.

## Background

- [recommendations-vibe/README.md](../recommendations-vibe/README.md): how Explore reads system vibes today,
  what the API offers (checked 2026-10-21), and the decisions behind `SystemVibe`, the shared ranking tables
  and the hourly check. Read its "What the API offers" and "Decisions" sections before #477 and #478.

## Decisions

- One issue at a time, branched from the top of the chain; no parallel worktrees.
- #479 and #478 start with an investigation that is reported to the user before a plan is written.
- #479 bounds memory by design: no query returns a library-sized list unless it holds only ids or numbers.
- #479 features ask Room for their answer (projections, `GROUP BY`, `observeBooksByIds`); full `Book` only for one book, the screen or a page.
- #479 sizes Apollo and Coil caches from the device heap limit and trims them on memory pressure.
- #479 includes the Library grid on AndroidX Paging 3, with filters, search, counts and filter options in SQL.
- #479 deletes `BooksRepository.books`, `GetAllUserBooksUseCase` and the full-book `allUserLists` once unused.
- #479 measures before/after on the smoke account on `LowHeap_Phone` with heap dumps.
