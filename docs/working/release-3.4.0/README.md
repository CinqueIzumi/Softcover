# 3.4.0 pick-up plan

The 3.4.0 release: the "Your record, safe" milestone (#42) plus the remainder of #481 (keep memory flat
however large the library grows). Issues are picked up one at a time, in the order below, with the
`pick-up-issue` skill (own worktree, own branch). #481 continues on its own branch and steps through
[481-plan.md](../481-plan.md), one lettered step per session, ticked there when it is green.

Every branch starts from the **top of the chain**: the last finished branch, named under `## Now`. Give that
branch as the base when the skill asks for one. A branch is finished once it is committed locally and its
worktree is removed; it then becomes the new top. Finished branches reach `release/3.4.0` as stacked PRs, one
per branch, in chain order.

## Now

- **State:** 3.3.2 is released and tagged. `release/3.4.0` exists locally only, made from `main` at the #518
  merge. `481-keep-memory-flat` (local only) is rebased onto it, with foundation on v0.6.0, in worktree
  `../Softcover-481`; 12d is uncommitted and its gates are red.
- **Next:** finish 12d from the list under 12d in `481-plan.md` `## Steps`. Never remove `../Softcover-481`
  while 12d is uncommitted.
- **Open questions:** sharing one page-credit walk per screen would be a new mechanism with replayed state;
  decide after step 16's device timings.
- **Verification:** 12d last FAILED `styleCheck :konsist:test --rerun` (konsist one-type-per-file, 9 files;
  detekt 3 findings).
- **Uncommitted:** worktree `../Softcover-481`: 12d (renames show as staged adds plus unstaged deletes since
  the rebase autostash; staging both sides restores them). Main checkout: tracker docs only.

## Order

- [x] Rebase `481-keep-memory-flat` onto `release/3.4.0`.
- [ ] #481 steps 12d, 13, 14a, 14b, 14c, 15 and 16, as `481-plan.md` lists them. The top of the chain.
- [ ] #276 Bound enrichment retries so dead dismissed rows can't stall the continue-series backfill.
- [ ] #139 Edit and delete past reading-progress entries.
- [ ] #138 Reading Sessions log screen.
- [ ] #260 Ask for page input after a reading session.
- [ ] #496 Show a book's deadline pace in percent when you log it in percent.
- [ ] #121 Private-corpus JSON export and import.
- [ ] Release 3.4.0 with the `release` skill (milestone #42 renamed to "3.4.0: Your record, safe" and
  closed), then merge `release/3.4.0` into `main` and merge the roadmap sync PR it opens.

## Decisions

- #481 is `kind:tech` and carries no milestone; it ships in 3.4.0 as the release's tech pick.
