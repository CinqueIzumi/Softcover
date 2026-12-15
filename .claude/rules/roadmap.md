---
paths:
  - "ROADMAP.md"
  - "scripts/roadmap/**"
  - ".github/workflows/roadmap.yml"
---

# Roadmap

**The roadmap lives in GitHub Issues, not in this repo.** The issue tracker is the one source of truth.

- **Issue** = one unit of work. **Milestone** = a small theme that ships as the next version once its issues are
  done. Clusters use **sub-issues**; blocking relationships are **native issue dependencies**, not prose.
- Labels: `area:*`, `scope:S|M|L`, `kind:feature|polish|tech|bug`, `needs-design`.
- Every item carries a stable tag in a hidden `<!-- sc-tag: B.4.3 -->` marker. Older commits and docs reference
  these tags, so search by tag to find an item's issue.
- Work with issues via `gh`. Close an item's issue from the PR (`Closes #123`) rather than editing any file.

**Milestones**

- Issues stay planned ahead in milestones, so the whole plan stays visible, in the app too.
- Size: `scope:S` = 1, `scope:M` = 3, `scope:L` = 8; a milestone holds about 12, with at most one large issue.
  A research-first issue counts its research only.
- A milestone is named by its theme. Its due date is its estimate and sets the order; adjust the dates as
  milestones ship. The `release` skill renames it to "<version>: <theme>" when it ships.
- A milestone ships when its issues are done. One open for about 4 weeks ships what is done and moves the rest
  to the next milestone.
- Intake: a bug in shipped code goes to the patch milestone; a small request on shipped code that needs no
  design goes to the current (earliest-due) milestone; anything else goes to its theme's milestone. A request
  that takes a milestone over its size moves another issue to the next milestone.
- A `needs-design` issue is planned only once its design is agreed; the design happens during the milestone
  before.
- Small polish issues carry no milestone and fill whichever milestone touches their screen.
- `kind:tech` issues carry no milestone; one is picked up per release.

**`ROADMAP.md` is generated — never hand-edit it.** Its content comes from the `description` field of each open
milestone.

- To change what it says, **edit the milestone description**, not the file. Each description opens with a
  `## <theme>` heading and never names a date.
- Open milestones are listed by due date, undated last (so "Under consideration" carries none); the first
  section's heading is prefixed "Next up:".
- `.github/workflows/roadmap.yml` regenerates it on any milestone change and opens a single pull request
  (`chore/roadmap-sync`); it never pushes to `main`, and further edits update that PR in place. It then
  dispatches the full gate on that branch, which is where the PR's required checks come from. Merging it
  publishes: the in-app Roadmap screen fetches the file from the default branch at runtime.
- A pull request touching `ROADMAP.md` runs `generate_roadmap.py --check` and **fails if the file was
  hand-edited**.
- **Closing a milestone removes its section** from the public roadmap, so closing one is a user-visible act.
- The only hand-written parts are `scripts/roadmap/header.md` (static caveats plus what has *shipped*) and the
  "Under consideration" footer in `scripts/roadmap/generate_roadmap.py`.
- Regenerate locally with `python3 scripts/roadmap/generate_roadmap.py --write`.
