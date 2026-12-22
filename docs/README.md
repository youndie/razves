# docs — razves

A size profiler for Kotlin/Native binaries that aggregates bytes into Kotlin packages and klib
modules, and a Gradle gate that fails a build when the binary grows. The documentation is layered;
links run top to bottom.

```
[ Research (why the architecture is what it is) ]
                     │
[ Feature (behaviour + BDD) ]
                     │
[ Service (module ownership, how it is built, quirks) ]
```

| Layer | Directory | Answers | Source of truth |
|---|---|---|---|
| Research | `research/` | *why* it is built this way; what is verified, what is a hypothesis | the artefacts and binaries each fact names |
| Feature | `features/` | *what* the tool does and *why*; BDD scenarios | this repository |
| Service | `services/` | which module owns what, how it is built, its quirks | this repository |

**No `screens/`** — there is no client. **No `api/`** — there is no HTTP surface; the two contracts
this project has, the Gradle DSL and the CLI arguments, live in
[`services/gradle-plugin.md`](services/gradle-plugin.md) §2 and [`services/cli.md`](services/cli.md)
§2 respectively. A missing directory is a valid answer; a renamed one is not — the docs-bootstrap
checks `make check` runs look for these names.

**Backlog** — [backlog.md](../backlog.md): the index and the decisions; the items themselves are
one file each in [`backlog/`](backlog/), cited as `[B-14](backlog/B-14-budget-gate.md)`.

## Where to start

**Read [`research/research-architecture.md`](research/research-architecture.md) first.** More of
this project's decisions are counter-intuitive than is usual, because the measurements contradicted
the plan in six separate places — §5 of that document collects them. A task started without it will
reach for the obvious approach, and the obvious approach here is wrong about the toolchain, about
what a Kotlin/Native binary is made of, and about which mangling scheme `_ZN` means.

Then the backlog, then the layer document the task belongs to.

## Conventions

- **`id`** in the frontmatter is unique and equals the filename.
- Cross-layer links are ids in the frontmatter and ordinary markdown links in the body.
- One document, one entity.
- **No number is written that was not measured**, and every measured number names what was measured
  and how. A figure with no provenance is a hypothesis wearing a suit.
- BDD scenarios describing behaviour that does not exist yet are marked *target*, and the documents
  that carry them are `status: draft` until the code does.
- **The primary consumer is a coding agent.** Every document carries code anchors. Do not duplicate
  what lives in code; give the path.
- Language: English throughout, including the research. Identifiers, flags and symbol names verbatim
  as they appear in the toolchain.

## Templates

`templates/` holds a copy of the document templates, so the format travels with the repository.

## Checks

```bash
pip install pyyaml
make check     # the gate and the reports, exactly what CI runs
make gate      # the blocking half alone: backlog index, cross-references, coverage map
make report    # the two reports: BDD coverage, code anchors (this one blocks: ANCHORS_ARGS)
make fix       # regenerate the backlog index, append missing coverage-map lines
```

The checks are docs-bootstrap's, at the version the `uses: youndie/docs-bootstrap@<tag>` line in
`.github/workflows/check.yaml` pins; the Makefile reads that line and fetches the same tag into
`.docs-bootstrap/`, so a local run checks with what CI checks with. Renovate bumps the line.

The reports are not gates: demanding a percentage of automated scenarios is meaningless
while nothing is implemented, and an anchor goes stale because of a refactor a machine cannot
distinguish from a path quoted as obsolete.

## Mutation testing

`core` and `gradle-plugin` apply sborka's `io.github.youndie.sborka.mutation` convention, which
brings in [kaputt](https://github.com/youndie/kaputt) and pins its version. Nothing is instrumented until
`mutationTest` is named on the command line. Then only the lines changed since `origin/main` get
mutants, and each mutant runs only the tests that reach it:

```bash
./gradlew :core:mutationTest -Pmutation.targets=jvm                        # lines changed since origin/main
./gradlew :core:mutationTest -Pmutation.targets=jvm -Pmutation.since=<sha>~1  # replay a fix
```

`gradle-plugin`'s tests run the plugin in a TestKit daemon, which kaputt reaches since
youndie/kaputt#13. Its baseline alone takes about four minutes, so name the lines with
`-Pmutation.since`. Three tests that apply razves by coordinate are left out in its
`build.gradle.kts`: no mutant can fail them. The first runs' survivors are in
[B-41](backlog/B-41-an-unruled-binary-without-a-hint.md).

## Coverage map

The list below is **checked** against the files on disk: a document missing here, or an entry with
no file behind it, fails `coverage_map.py`. The grouping and the descriptions are written by a
person — the machine only guards the membership.

### Research (2)

- [x] [research-architecture](research/research-architecture.md) — what was measured on four real
  Kotlin/Native binaries, the nine decisions that follow, and the six places the measurements
  contradicted the brief
- [x] [research-profiler](research/research-profiler.md) — whether a sampling profiler can sit on
  razves' symbol table: what a signal handler may do in a Kotlin/Native process, what the
  sampling rate really is, and what it costs

### Services (3)

- [x] [core](services/core.md) — the ELF and Mach-O readers, the mangling grammar, the report model
  and the arithmetic that must hold; knows nothing about Gradle
- [x] [gradle-plugin](services/gradle-plugin.md) — `sizeReport`, the budget gate, and the baseline
  task that is deliberately not part of `check`
- [x] [cli](services/cli.md) — the same attribution for a binary nobody here built, including module
  attribution when pointed at klibs

### Features (3)

What the tool computes:
- [x] [feature-size-report](features/feature-size-report.md) — reconciliation, origin, Kotlin
  detail, and the `unattributed` line that is a required row rather than a failure

What makes it usable:
- [x] [feature-size-diff](features/feature-size-diff.md) — row-level deltas against a committed
  baseline; also how the `-Xbinary` flag table gets produced
- [x] [feature-size-budget-gate](features/feature-size-budget-gate.md) — `budget` and
  `deltaPerChange`, and a failure message that names the rows that moved
