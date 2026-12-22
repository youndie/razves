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
youndie/kaputt#5). `core` and `gradle-plugin` apply it.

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
daemon. Until youndie/kaputt#13, kaputt neither recorded coverage there nor activated a mutant there,
and all 105 mutants of the three latest fixes (B-28 `8ce41b8`, B-39, B-40) came out as never
executed. With #13:

```bash
LOCAL=1 ./gradlew --no-configuration-cache :gradle-plugin:mutationTest -Pmutation.since=8ce41b8~1 -Pmutation.targets=jvm
```

The run: 105 mutants, 0 never executed, 67 killed, 38 survived, in 44 min on the Mac (the baseline
alone is 239 s). The survivors, read by hand:

- **A hole: the size units.** `Int.MiB`, `Int.KiB` and `Int.percent` (`SizeRules.kt:39-45`, twelve
  survivors) can take a wrong factor or divide instead of multiplying, and nothing fails. The tests
  set `1.KiB` and `500.MiB` against binaries far from either, `0.percent`, which is zero under any
  factor, and `3.percent` where there is no baseline to compare with.
- **Not seen from a Mac: tasks that follow a disabled link task.** `linkable` can be `true` and each
  `task.enabled = linkable.get()` can go (`NativeBinaries.kt:63`, `:66`, `:100`, `:108`, `:133`).
  `aTargetThisHostCannotLinkIsSkippedRatherThanFailingCheck` is the test for it, and it skips itself
  on a Mac, which can link every target it declares. By reading, not by a run: on Linux that test
  covers the report and the gate, which `check` runs, and still not `sizeBaselineWrite` and
  `sizeDiff`, which it does not.
- **A hole: `-Prazves.skip=false`.** `it != "false"` (`NativeBinaries.kt:147`) can become `true` and
  nothing fails: the one test of the property passes `true`.
- **A hole: the text reports' names.** `.txt`, `-diff.txt` and `-budget.txt` (`NativeBinaries.kt:88`,
  `:118`, `:150`) can be emptied: no test opens those files.
- **Not holes: task descriptions.** The sixteen survivors in `description` strings and their
  `setDescription` calls are text for `gradle tasks`.

On the way, kaputt learned two things that `gradle-plugin` needs:
- it runs what the `test` task depends on, including the publication to `build/test-repository`
  (youndie/kaputt#11);
- it can leave single tests out (youndie/kaputt#12), which `gradle-plugin/build.gradle.kts` does.
  Three tests apply the plugin by coordinate from that repository, and no mutant can fail them:
  - `razvesIsConsumableByCoordinateRatherThanOnlyByClasspath`;
  - `aProjectWithNoKotlinPluginAppliesRazvesAndSimplyGetsNoSizeTasks`;
  - `razvesAppliedBeforeTheKotlinPluginStillGetsItsTasks`.
