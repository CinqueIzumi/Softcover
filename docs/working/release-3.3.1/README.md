# 3.3.1 pick-up plan

The 3.3.1 milestone ("Fresh picks"): three Explore issues, picked up strictly one at a time, in the order
below, with the `pick-up-issue` skill (own worktree, own branch). Only one worktree exists at a time.

Every branch starts from the **top of the chain**: the last finished branch, named under `## Now`. Give that branch as the base when the skill asks for one. A branch is
finished once it is committed locally and its worktree is removed; it then becomes the new top. Finished
branches reach `release/3.3.1` as stacked PRs, one per branch, in chain
order.

## Now

- **State:** nothing started. Milestone 3.3.1 and issues #477, #478 and #479 are filed; the roadmap PR is
  merged; `release/3.3.1` is cut from `main` (local). **Top of the chain:** `chore/remove-release-3.3.0-plan`
  (local, removes the 3.3.0 plan and adds this one).
- **Next:** pick up #479 from `chore/remove-release-3.3.0-plan`. Ask the user for the reporter's full logs first.
- **Open questions:** none.
- **Verification:** none yet.
- **Uncommitted:** nothing.

## Order

- [ ] #479 Keep Explore from running out of memory on low-memory devices. A user-reported crash, so first.
  Reproduce with a capped heap and a large library, take a heap dump, report the cause and its before/after
  peak heap use before fixing.
- [ ] #477 Generate a reader's vibes when Hardcover has none yet. Small, and it changes the vibe refresh that
  #478 extends, so it lands before it. Read the new mutation from the live schema; it is not in
  hardcoverapp/hardcover-docs yet.
- [ ] #478 Show picks for you next to picks from recent reads on Explore. Starts with the investigation
  (each Discover section's vibe type and slug, and why the recent-reads rail lags), reported before the
  plan. Builds on #477's refresh.
- [ ] Release 3.3.1 with the `release` skill (version name, build number, changelog, roadmap header), then
  merge `release/3.3.1`.

## Background

- [recommendations-vibe/README.md](../recommendations-vibe/README.md): how Explore reads system vibes today,
  what the API offers (checked 2026-10-21), and the decisions behind `SystemVibe`, the shared ranking tables
  and the hourly check. Read its "What the API offers" and "Decisions" sections before #477 and #478.

## Decisions

- One issue at a time, branched from the top of the chain; no parallel worktrees.
- #479 and #478 start with an investigation that is reported to the user before a plan is written.
