# Claude setup: token baseline

On 2026-11-30 the Claude setup switched from routing every change through implementer / test-writer /
reviewer agents to building in the main conversation, with one reviewer pass per branch. Compare after the
next few issues ship.

## Baseline (sessions since 2026-11-01 with 20+ turns)

| Measure | Before |
|---|---|
| Sessions | 59 |
| Main turns per session | 80 |
| Mean main context | 133K |
| Main-thread tokens per session | 12.0M |
| Sessions peaking above 200K | 20 |
| Agent runs per session | 6.6 |
| Cost per run: test-writer / reviewer / implementer | 0.5M / 0.5M / 1.1M |
| Cost per run: Explore / Plan / general-purpose (on Opus then) | 2.3M / 4.7M / 4.0M |
| Startup context of a fresh session | ~35K |

## Changed outside the repo (not in git)

Backups of every file below are in `~/.claude-softcover/backups/setup-cleanup-2026-11-30/`.

- `~/.claude-softcover/settings.json`: `autoCompactWindow` 400000 → 200000 (Opus, Fable),
  `env.CLAUDE_CODE_SUBAGENT_MODEL=sonnet`, the Social Deal `autoMode.environment` block removed.
- `~/.claude/CLAUDE.md` (shared with the other setup through a link): `document-code` loads once per session.
- `~/.claude/skills/pick-up-issue/SKILL.md` (shared): no Plan agent, narrow mapping, build in the main
  conversation, reviewer once per branch, fresh session past ~100K.
- `~/.claude-softcover/skills/`: links removed for adaptive, android-intent-security,
  android-permissions-security, android-profiler, navigation-event.
- Memory: 10 procedural rules moved to `memory/archive/` and dropped from `MEMORY.md`.
- The `rhaydus-adopt` edit takes effect only after the plugin is reinstalled (`.claude/rules/foundation.md`).

## Commits

Foundation `6c6fdb8` on `chore/token-lean-agents`, then Softcover "Build in the main conversation and run the reviewer
once per branch" on `chore/lower-context-budget` with the pointer. Neither is pushed; push the foundation commit first.

## Remaining clean-up

- [x] Explore runs on Sonnet through `~/.claude-softcover/agents/Explore.md` (`model: sonnet`); probe
  transcript showed `claude-sonnet-5-5`. Plan is no longer launched by the setup.
- [x] Context-budget hook: stronger hard-stop wording (user's pick), foundation working tree, uncommitted;
  takes effect after the plugin reinstall.
- [x] Off in settings: `disableClaudeAiConnectors`, `syncClaudeAiSkills: false`, `syncClaudeAiPlugins: false`
  (skills synced as a plugin ignore the skills flag). Easel is off through `/config` (Auto charts). The
  `~/.claude-softcover/skills/synced` link is removed. Checked after a restart (2026-11-30): no
  `anthropic-skills:*` or easel skills load.
- [ ] `subagentPromptCacheTtl: "1h"` set; compare subagent cache writes against reads in § Compare.
- [x] Doc budgets: caps kept on CLAUDE.md / `## Now` / tracker READMEs, rules 60L, `docs/reference/**` rows
  removed, sync-cost follow-up in `sync-cost.md`.
- [x] Foundation: over-budget ratchet removed (hook, `CheckDocBudgetsTask`, tests, docs), uncommitted on
  `chore/token-lean-agents`; every budget is a hard limit. Reviewer and plugin reinstall still owed.
- [x] Main model: stay on Opus at default effort (quality first); revisit after § Compare.
- [x] Fixed `modelSettings` key `claude-fable-5-1` → `claude-fable-5-2`. Backup of the pre-change settings:
  `settings.before-remaining-cleanup.json` in the backups dir.

## Compare

- [ ] Run `CLAUDE_CONFIG_DIR=~/.claude-softcover python3 foundation/claude/plugins/rhaydus-kotlin/scripts/token-usage.py --since 2026-12-01 --min-turns 20`
  and fill an "After" column for each measure above.
- [ ] Judge quality next to the numbers: fix rounds per issue, what the one reviewer pass still finds, and
  test quality against `.claude/rules/tests.md`.
- [ ] Decide: keep, adjust (for example bring back a per-stage reviewer), or revert. The pre-change config is
  in `~/.claude-softcover/backups/setup-cleanup-2026-11-30/`.
