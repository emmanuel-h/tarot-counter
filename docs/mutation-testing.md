# Mutation Testing

## What is mutation testing?

Mutation testing is a technique that validates how thorough our test suite really is.
The tool (PIT) automatically modifies ("mutates") the compiled bytecode — for example, it might change a `+` to a `-`, flip a `true` to `false`, or remove a conditional — and then re-runs the unit tests against each mutated version.

- **Killed mutant** — at least one test failed on the mutation → the tests caught the bug. Good.
- **Survived mutant** — all tests still passed on the mutation → the tests missed this case. This reveals a gap.

A high mutation score means the tests would catch real bugs introduced into the production code.

## Tool: PIT (Pitest)

We use [PIT](https://pitest.org) (version: `pitest` in `gradle/libs.versions.toml`), invoked directly as a `JavaExec` Gradle task.

> **Why not the `info.solidsoft.pitest` Gradle plugin?**
> Under AGP 9.x, the plugin's `PitestPluginExtension` is registered inside the plugin's own
> `afterEvaluate` hook. This hook never fires under the current AGP / Gradle version pairing,
> leaving the extension `null` and causing the task to fail silently.
> Calling PIT's command-line entry point via `JavaExec` bypasses the plugin entirely and works
> with any Gradle/AGP version.

## Running mutation tests

```bash
# Run PIT on the debug unit-test variant
./gradlew pitest

# The HTML report opens in a browser
open app/build/reports/pitest/index.html
```

The task compiles the debug variant first (`compileDebugKotlin`), then runs PIT against the
`testDebugUnitTest` classpath.

## Quality gate

The build **fails** if a single mutant is not killed (`--maxSurviving 0`), including mutants
in code no test covers.

- A mutant survives in our code → write a test, or simplify the code if the mutated part is useless.
- A class cannot run on the JVM (Compose screen, Android I/O…) → add it to `--excludedClasses`
  in `app/build.gradle.kts` with a comment explaining why.

We don't use `--mutationThreshold 100`: PIT rounds the score, so 605 killed out of 606 would pass.

## What is analysed

Only our own production code is mutated:

- **Included**: `fr.mandarine.tarotcounter.*`
- **Excluded** (no meaningful unit-test coverage or not runnable on JVM):
  - Compose screen composables (`GameScreenKt`, `LandingScreenKt`, etc.) — only exercised by instrumented tests
  - `MainActivity` — Android lifecycle, cannot run on JVM
  - `GameStorage` — DataStore I/O, cannot run on JVM
  - `PlayReviewLauncher` — Play In-App Review wrapper, needs an Activity and Play Services (its decision logic, `ReviewPromptPolicy`, is mutated)
  - Kotlin serialization-generated classes (`*$$serializer`, `*$serializer`)
  - Compose compiler-generated singletons (`ComposableSingletons*`)
  - Material theme declarations (`ui.theme.*`) — pure style constants, no logic
  - Auto-generated `R` and `BuildConfig` classes
  - Test files themselves (`*Test`, `FakeGameStorage`)

## Compiler-generated code

Kotlin adds code we never wrote, and PIT mutates it too. No test can kill those mutants, so
the `:pitest-kotlin-filter` module (a small PIT plugin, never shipped in the app) drops them:

| Dropped | Why it cannot be killed |
|---|---|
| Removed null / overflow checks (`Intrinsics.checkNotNull…`, `throwOnFailure`, `throwCountOverflow`…) | They only act on impossible values |
| The state machine of `suspend` lambdas (`COROUTINE_SUSPENDED`, `return Unit`) | Generated around our calls; the result is unused |
| `return emptyList()` → `return Collections.emptyList()` | Same value |
| Bodies of inlined library functions (`count {}`, `any {}`…) | Library code; our own `{ … }` lambda is still mutated |

This keeps classes such as `GameViewModel` and `GameModelsKt` under test instead of excluding
them completely. Before widening a rule, check that it drops no mutant that was killed.

## Reading the HTML report

Open `app/build/reports/pitest/index.html` after a successful run.

- Green line numbers — covered and mutant was killed.
- Red line numbers — a mutant survived here; a new assertion is needed.
- Click a class name to see which mutations survived and on which line.

## Adding mutation tests

When PIT reports a surviving mutant:

1. Open the HTML report and find the surviving mutant's location.
2. Write a unit test in `src/test/` that specifically exercises that branch or arithmetic.
3. Re-run `./gradlew pitest` and confirm the mutant is now killed.

## Integration with the implement-issue workflow

The `/implement-issue` skill runs `./gradlew pitest` as a validation step after the regular
unit tests pass. If any mutant survives, the implementation is not complete —
additional tests must be written to cover the gaps before the PR can be opened.
