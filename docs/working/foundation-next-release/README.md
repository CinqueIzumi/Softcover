# Next foundation release

The changes queued for the next nl.rhaydus foundation tag after v0.4.0. Each one is built on a branch inside
`foundation/` per `.claude/rules/foundation.md`, then the tag is cut and Softcover's pointer moves to it.

## Now

- **State:** not started; nothing is built in `foundation/` yet.
- **Version:** not chosen yet.
- **Next:** the blank-line gate below.

## Changes

- [ ] **Gate doubled blank lines.** Add ktlint's standard `no-consecutive-blank-lines` rule to the foundation
  engine (`ktlint-rules/.../RhaydusKtLintEngine.kt`), forced on the way `indent` is, so `ktlintFormat` collapses
  a doubled blank line and `ktlintCheck` fails on one. The engine runs a fixed rule list, so a consuming app's
  `.editorconfig` cannot turn the rule on. Before adopting it, dry-run it over Softcover to see whether it does
  more than collapse doubled blanks (for example strip blank lines that `code-style.md` wants), then run
  `ktlintFormat` across Softcover with the pointer bump.
- [ ] **Wrap multi-argument calls that have a trailing lambda.** `MultiArgWrappingRule`
  (`ktlint-rules/.../MultiArgWrappingRule.kt`, `shouldWrapArgumentList`) skips every call that has a trailing
  lambda, so `items(items = state.cards, key = { it.id }) { card -> CardRow(card = card) }` passes `ktlintCheck`.
  `code-style.md` only exempts the trailing lambda from the argument count: `runTest(dispatcher) { ... }` stays
  inline because it has one argument, but two or more value arguments still break one per line. Found in
  BinderBird's card search screen, where the gate passed on that line. Narrow the exemption to calls with fewer
  than two value arguments (keep the collection-factory exemption), update the rule's KDoc, which currently
  documents `LaunchedEffect(a, b) { … }` as staying inline, and add rule tests for both cases. Before
  adopting it, dry-run it over Softcover and BinderBird to size the reformat.
- [ ] **Stop `ExpandableFlowRow` composing a stale index.** `placeItems`
  (`designsystem-core/.../layout/ExpandableFlowRow.kt:81-82`) subcomposes each item under its key with
  `{ spec.itemContent(index) }`, capturing the index of the last measure. When the list shrinks, Compose
  recomposes the old slot before the next measure, so `itemContent` runs with an index past the new end and
  the caller's `list[index]` throws (`IndexOutOfBoundsException: index: 4, size: 4`, seen in Softcover's
  Library filter sheet when a tag chip moves into the chosen chips); a shifted key also briefly draws the
  wrong item. Have each slot resolve its current index from its key at composition (nothing once the key is
  gone), and add a test that removes the last keyed item.
- [ ] **Move screen previews out of the screen `object`.** `docs/toad-architecture.md` (Conventions, "All of a
  screen's composables are `private` members") says a `@Preview` goes inside the screen `object`, but Android
  Studio does not render a preview declared as an object member. Rewrite the rule: the render function
  `XScreen.Screen(state, runAction)` is public (as step 7 of the same doc already says), and its previews are
  private top-level functions in the screen's file that call it. Found in BinderBird's card search screen.
- [ ] **Make the Konsist test see source changes.** `KonsistConventionPlugin`
  (`build-logic/.../KonsistConventionPlugin.kt`) points the `Test` task's `workingDir` at the root project but
  declares no inputs on the sources Konsist scans, so `:konsist:test` stays up to date or comes from the build
  cache after a source edit and passes stale. Declare every module's Kotlin sources as task inputs (relative
  path sensitivity, so the cache still hits across checkouts), and add a build-logic test that a source edit
  reruns the task. Found when six one-type-per-file violations passed Softcover's local `check` but failed CI.

## Decisions

- The rule ships as a foundation gate, not as an agent memory note.
