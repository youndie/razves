---
id: B-41
title: "An unruled binary's message with no hint, and the gradle plugin under mutation testing"
status: open
priority: P3
size: S
stage: stage-2-gradle
epic: feature-size-budget-gate
---

# B-41 — An unruled binary's message with no hint, and the gradle plugin under mutation testing

Mutation testing came to razves through sborka's `sborka.mutation` convention (kaputt,
youndie/kaputt#5). `core` applies it; `gradle-plugin` does not yet.

## core

The two latest fixes that wrote `core`'s code were B-39 `e89822a` and B-40 `072805d`. Replayed on the
JVM:

```bash
LOCAL=1 ./gradlew --no-configuration-cache :core:mutationTest -Pmutation.since=e89822a~1 -Pmutation.targets=jvm
```

The run: 11 mutants, 6 killed, 5 survived, in 16 s. All 11 are in `Budget.unruled`, the message for
a binary that no size rule covers.

- **A hole: `rulesHint` left unset.** `request.rulesHint?.let` can become `!!` and nothing fails, so
  no test builds an unruled message without a hint. The Gradle plugin always sets one; a caller of
  `core` that does not set one is untested.
- **Not holes: the message's punctuation.** The `": "` and `" "` separators, `". Set one with "` and
  the closing `"."` can each be emptied. The tests read the message for its facts — the binary, the
  measure, "no size rule" — and not character by character. That is a choice, not a gap.

## gradle-plugin

Every test of the Gradle plugin goes through TestKit, so the plugin's code runs in a separate Gradle
daemon. kaputt neither records coverage there nor activates a mutant there (youndie/kaputt#13). On
the three latest fixes (B-28 `8ce41b8`, B-39, B-40), all 105 mutants came out as never executed.
`gradle-plugin` gets the convention once #13 is fixed.

On the way, kaputt learned two things that `gradle-plugin` will need:
- it runs what the `test` task depends on, including the publication to `build/test-repository`
  (youndie/kaputt#11);
- it can leave single tests out (youndie/kaputt#12). Three tests apply the plugin by coordinate from
  that repository, and no mutant can fail them:
  - `razvesIsConsumableByCoordinateRatherThanOnlyByClasspath`;
  - `aProjectWithNoKotlinPluginAppliesRazvesAndSimplyGetsNoSizeTasks`;
  - `razvesAppliedBeforeTheKotlinPluginStillGetsItsTasks`.
