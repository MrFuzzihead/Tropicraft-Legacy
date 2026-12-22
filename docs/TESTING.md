# Testing

Three things are wired up, all of them in `addon.gradle.kts` (the GTNH convention applies it automatically):

| Layer | Where | Command |
|---|---|---|
| JUnit 4 + Mockito unit tests | `src/test/java` | `./gradlew test` |
| In-game test mod (not shipped) | `src/gameTest/java` | `./gradlew gameTestServer` |
| Coverage (unit, in-game, combined) | `build/reports/jacoco/` | `./gradlew jacocoTestReport jacocoCoverageSummary` |

`./gradlew check` runs the unit tests, the coverage floors, spotless and the licence checks, and compiles the game
test mod. It does **not** boot the game; that is a separate command because it needs a server directory and takes
about 30 seconds.

## Unit tests

* JUnit 4.13.2 and Mockito 4.11.0 (`mockito-core` + `mockito-inline`). Mockito 4 is the last line that supports Java
  8, and the `Test` tasks are pinned to a Java 8 toolchain to match what the mod targets: a Java 8 JDK must be
  installed (auto-detected from the usual locations).
* `testCompileClasspath`/`testRuntimeClasspath` extend `compileOnly`, because production classes extend Minecraft and
  Forge types that only exist on that configuration - without it a test cannot even load the class under test.
* Two things about the 1.7.10 runtime are worth knowing before writing a test:
  * `new ItemStack(item)` does not store the item directly. `ItemStack.getItem()` resolves through
    `Item.delegate`, which the `Item` **constructor** populates from the item registry, so `new Item()` behaves like
    a registered item and `Mockito.mock(Item.class)` does not (`delegate` is null, `getItem()` returns null, every
    comparison then matches). Use real `new Item()` instances.
  * `ItemValues.items`/`itemsBuyable` are process-wide state filled at mod init; tests that add entries must restore
    the lists (see `ItemValuesTest`).

Coverage floors live in `addon.gradle.kts`:

* `jacocoTestCoverageVerification` - 0.5 % line coverage over the whole mod. That is the measured baseline, not a
  target; raise it when the suite grows.
* `jacocoEconomyCoverageVerification` - 90 % line / 80 % branch over `net.tropicraft.economy`, the one package with a
  real suite.

Excluded from coverage because they cannot be measured meaningfully headless: `Tags` (generated),
`net.tropicraft.client.**`, `net.tropicraft.mixins.**` and `net.tropicraft.gametest.**`.

## Structural guard: methods that call themselves

`SelfRecursionGuardTest` fails the build when a method passes its own parameters straight back into the same overload.
That is always infinite recursion (identical arguments cannot select a different overload), it compiles, it legally
overrides a supertype method, and it only fails at runtime - which is exactly what shipped in 6.2.6 and crashed in
issue #54, where `RenderEIH#doRender(Entity, ...)` called `this.doRender(entity, ...)`.

* Scanner: `net.tropicraft.lint.SelfRecursionLint`, in test sources only. No parser dependency - comments and
  string/char literals are blanked out (offsets preserved, so line numbers are exact), then declarations are found by
  identifier + paren + body brace. Runs offline on the Java 8 test toolchain.
* Coverage: `src/main/java` and `src/gameTest/java`. Test sources are skipped on purpose, since the fixtures in
  `SelfRecursionLintTest` contain the bad shapes deliberately.
* Deliberately not reported, so it can gate the build: intentional recursion (`f(i + 1, height)`, `walk(node.getParent())`),
  delegation to a differently named helper (`this.renderEIH(...)`) or to `super`, and explicit upcasts
  (`this.foo((EntityLiving) entity)`), because those all change the argument text.
* Reviewing a hit: the fix is to delegate to `super` or to a named helper, as in `RenderEIH#renderEIH` or
  `RenderWaterMobBase#renderWaterMob`. If a pass-through recursion is ever genuinely needed, add
  `path/to/File.java#methodName` to `SelfRecursionGuardTest.ALLOWED` with a comment saying why.
* `SelfRecursionLintTest` is the guard's own fixture suite: it feeds the pre-fix `RenderEIH` body in, asserts one
  finding, and asserts silence for each accepted shape. A scanner that silently stopped matching would still pass the
  source check, so those fixtures are what keep the guard honest.

## In-game tests

`src/gameTest/java` is a separate, never-shipped `@Mod` (`tropicraftgametest`). It boots a dedicated server, runs its
checks at `FMLServerStartedEvent`, writes the result to `build/gametest/report.txt` and exits. The Gradle task reads
that file rather than the JVM exit code, because FML boots a *crashed* server with status 0 - a run that dies before
reporting fails the build with "the in-game test mod never reported a result".

Prerequisites (once):

```sh
mkdir -p run/server && echo "eula=true" > run/server/eula.txt
```

Then:

```sh
./gradlew gameTestServer
```

Each run starts from a fresh `run/server/world` (the task deletes it first): the checks assert on worldgen state,
and chunks left over from a previous run are already generated and decorated.

What the current checks cover - all of it needs the real game:

| Check | Guards |
|---|---|
| the village schematic resolves, is extracted, and parses through CoroUtil | the P0 where villages silently generated nothing |
| a `TownKoaVillage` queues a build job | the same path end to end |
| the Koa pearl, every shell variant and fish resolve in `ItemValues` | the identity-comparison bug that made trading impossible |
| `EntityDart.getPotionId` bounds-checks unknown types | the `ArrayIndexOutOfBoundsException` from an NBT `dartType` |
| an ocean column does not sand over inland columns | the per-column state leak in `replaceBlocksForBiome` |
| every Tropicraft block registry name is `tropicraft:tile.<name>` | the invariant the village schematic's `blockTranslationMap` depends on |
| every Tropicraft entity has a unique network id and round-trips through the entity registry | accidental renumbering, duplicate registrations |
| a Koa chest fills its household, replaces dead members, and does not re-spawn while its members are out of range | the chest spawning a fresh pair on every visit while the old pair was still alive |
| a tropical fish ticks | the fish state machine after the dead school-spawn path was removed |
| every Tropicraft item/block is named `item.tropicraft:*` / `tile.tropicraft:*` | the item/block naming convention, i.e. every `getUnlocalizedName` in the mod |
| the crafting/smelting recipes involving Tropicraft are unchanged | a count + CRC32 fingerprint of every such recipe, listed in `build/gametest/recipes-*.txt` |
| a creative player's hit does not become a Koa's target / a creative player is not an enemy | target acquisition, including CoroUtil's retaliation path (#50) |
| a passive animal is not a hostile mob | `IMob` classification (spawn caps, peaceful handling) |
| hostile mobs do not survive peaceful | the peaceful rule across all four hostile mob families |
| mineral sands blend across chunks | the decorative sand field: patches wider than a chunk with dithered edges |
| coral reefs span chunks | the reef generator's spread, so a reef is not one 12-block patch |
| mineral sands blend across chunks | (unchanged, but now sweeps several locations so it holds for any world seed) |
| deferred decoration flushes when its neighbourhood loads | the deferred-decoration gate and the throttled sweep |
| the shutdown flush decorates parked chunks | the shutdown decoration flush, through `ChunkProviderServer.loadChunk` |
| the Tropicraft dimension generates | worldgen smoke test |
| the drink mixer mixes its documented recipes (either ingredient order, the mug first or last, a pair of two additives, two primaries and a duplicate refused, the drink collected into the inventory) | the ingredient gate that made "Sugar + Lime" - and every other additive-first click - do nothing (#53) |
| every Tropicraft drink ingredient has a `en_US.lang` entry under the name it reports | the Limeade tooltip reading `Sugar / Lime / item.bucketTropicsWater.name` |
| overworld tropical flowers cover ~1% of a warm grass chunk, and no chunk becomes a meadow | the 6.2.5 terrain snap waking up ten flower features per chunk, ~10% of a chunk's surface (#52) |
| overworld tropical flowers respect the biome gate (taiga/ice plains/plains/forest/mesa get none, savanna does, and the gate is switchable) | tropical flowers appearing in every grassy overworld biome |
| the overworld flower rate follows `flowersPerChunkInOverworld` | the density knob doing nothing |
| overworld Eastern Island Heads follow `eihChanceInOverworld`, including 0 to switch them off | one head every 160 blocks, in every biome |

The flower checks run on a flat grass platform with fixed per-chunk seeds rather than on real generated chunks: the
same code measured 0.2, 17 and 24 flowers per chunk depending on which region the run's random world seed produced.

To add a check, add a method to `ServerGameTests` and call it from `runAll()`; use the `assertTrue(name, condition,
detail)` helper so the log, the exit code and the report agree. Anything that only needs to be *computed* belongs in
`src/test` instead - it is far cheaper to run.

## Coverage from the game run

The game test run is started with the JaCoCo agent (`addon.gradle.kts`, `-PgameTest` block) which writes:

* `build/jacoco/gameTest.exec` - the coverage data,
* `build/jacoco/gameTest-classes/` - every class the agent instrumented, as `<name>.<classid>.class`.

Those class files are the point: in a Forge dev launch the classes reach the agent *after* FML's transformer chain,
so 253 of the 256 Tropicraft classes differ from the files in `build/classes` (measured on this project). Their
JaCoCo ids therefore do not match the on-disk class files, which is why the in-game data cannot simply be merged into
the unit report - it would match nothing but the three classes FML left alone.

So there are two reports and one summary:

```sh
./gradlew jacocoTestReport        # build/reports/jacoco/test/html/        - unit tests
./gradlew gameTestServer          # also runs jacocoGameTestReport
                                  # build/reports/jacoco/gameTest/html/    - in-game, against the dumped classes
./gradlew jacocoCoverageSummary   # build/reports/jacoco/summary.txt      - unit, in-game and combined
```

`jacocoGameTestReport` normalises the dump (`normalizeGameTestClasses` strips the class id from the file names) and
reports against it. `jacocoCoverageSummary` computes the union of executed source lines, which is the closest thing
to a single "covered by any test" number that two different class-id spaces allow. Snapshot from the P1 batches
(it shrinks when code is deleted; it says `STALE` if `gameTest.exec` is newer than the report it is reading):

```
jacoco coverage (executed source lines)
  unit tests : 363 (2.3%)
  in-game    : 3075 (19.1%)
  combined   : 3341 (20.8%) of 16089 measurable

Note: nothing in this harness renders anything. Renderer changes (`RenderWaterMobBase`) and model/animation changes
(`ModelKoaMan`, `ModelTropiCreeper`, `ModelAshen`) are verified by hand in a client; the checklist for the last such
change is in CODE-REVIEW.md §20.4. The one renderer failure that is catchable without a client - a method delegating to
itself instead of to `super`, which is issue #54 - is covered by `SelfRecursionGuardTest` above.
```

The in-game run is most of the coverage because a dedicated server loads and touches a large part of the mod while
starting up. That is real (those lines executed) but also shallow - the useful signal is in the depth of the checks,
which is why the in-game suite asserts behaviour rather than just booting.

## CI

`.github/workflows/build-and-test.yml` runs the GTNH reusable workflow for the build, generic server smoke test,
and the usual static/unit checks. Its `full-test-harnesses` job also runs `check`, `gameTestServer`,
`jacocoTestReport`, `jacocoGameTestReport`, and `jacocoCoverageSummary`. The job creates the required server EULA and
world properties, runs the in-game suite in a fresh world, and uploads the reports and server logs as an artifact.
The game test therefore runs in full on every PR and push to `main`/`master`, rather than only being compiled by
`check`.
