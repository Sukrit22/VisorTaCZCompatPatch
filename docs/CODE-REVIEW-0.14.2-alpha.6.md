# Code review • Visor TaCZ • 0.14.2-alpha.6

Reviewed 2026-12-15 against `159608e` on `codex/tacz-1.2-upgrade`. This is a first review across the repository. The deep inspection followed the paths below. Individual model transforms, every mixin target at runtime, and every line of every loader adapter still need separate review.

**Recommendation.** Keep the shared item session, server-owned inventory and TOML catalog. Prioritize consistent inventory recovery, calibration saves and input cancellation before adding more dual profiles. A loader rewrite would leave the first six problems below intact.

“Reproduced” means a focused local experiment reached the stated result. “Source” means the code path is present, with live impact still to be tested. “Risk” marks an outcome that depends on runtime timing or configuration. No mod behavior changed during this review.

## Highest priority

### 1. Uninstall preparation can report success with a pending single-item reservation • Source

[ServerEvents.java, lines 11–13](../src/main/java/dev/visorcompat/tacz/server/ServerEvents.java#L11) normalizes tactical state, clears the active single session, clears dual state and always reports success. [ServerPhysical.clear](../src/main/java/dev/visorcompat/tacz/server/ServerPhysical.java#L87) restores only the stack attached to a live session. [Single login recovery](../src/main/java/dev/visorcompat/tacz/server/ServerPhysical.java#L83) and [dual cleanup](../src/main/java/dev/visorcompat/tacz/server/DualPhysicalServer.java#L136) both have full-inventory scans.

A previously stored item brought back into an unselected slot after login can have a saved single marker with no live session. That is precisely the case the command's message asks the user to handle. Removing the addon then leaves the reserved count inaccessible to native gameplay. This is a missing recovery path, not evidence of the previously reported inventory duplication.

**Change and verify.** End live sessions first, recover each marker type from the actual carried stacks, then verify there are no unresolved markers before reporting success. Keep the slot unchanged. Test a nonselected stack with no session, a zero marker, two identical items, a moved item and two consecutive preparations. Also test an invalid marker for which [restore](../common/core/src/main/java/dev/visorcompat/tacz/physical/MagazineReservation.java#L33) declines the operation. Report unresolved slots instead of clearing their data.

### 2. A failed calibration save can persist part of the edit • Reproduced

[CalibrationScreen.java, lines 89–94](../src/main/java/dev/visorcompat/tacz/client/CalibrationScreen.java#L89) saves the base store before saving the attachment store. The UI records its new baseline only after both succeed. Each [base save](../src/main/java/dev/visorcompat/tacz/client/CalibrationStore.java#L45) and [attachment save](../src/main/java/dev/visorcompat/tacz/client/SightCalibrationStore.java#L33) replaces a file independently.

In an isolated Forge configuration I saved a base X value of 0.031, blocked creation of the attachment temp file, then called the two production saves in screen order. The second threw `AccessDeniedException`. Reading the base file returned **0.081**, the attempted new value. The attachment file was absent. This exercise used the stores directly, without launching the screen.

**Change and verify.** Validate both edited values, stage all changed files, retain rollback data and publish the new in-memory baseline after both replacements succeed. If rollback fails, tell the user exactly which file changed. Inject failure on the second write and second move. Check both files, previews, Cancel and a fresh load. A temp file for each individual save alone does not make the pair transactional.

### 3. One save can freeze every bundled default • Reproduced

[CalibrationFiles.read](../src/main/java/dev/visorcompat/tacz/CalibrationFiles.java#L14) overlays local entries on bundled entries. [CalibrationStore.save](../src/main/java/dev/visorcompat/tacz/client/CalibrationStore.java#L49) serializes that merged map. Editing one bundled profile in a fresh temporary directory produced **70 local keys**. Later bundled corrections lose to those local copies for items the player never edited. This can explain differences between fresh and older configurations. It does not establish the cause of any specific headset report.

**Change and verify.** Keep user overrides separate from the read-only defaults. Save only keys that the user explicitly edited. Preserve ambiguous existing entries, including intentional values equal to a former default. Offer a backed-up, user-visible comparison for existing full files. Check that editing A leaves an upstream change to B visible after restart. The [holster store](../src/main/java/dev/visorcompat/tacz/client/HolsterStore.java#L13) already separates fallback lookup from saved values.

### 4. Reset leaves three input flags armed • Reproduced

[PhysicalClient.java, lines 15–25](../src/main/java/dev/visorcompat/tacz/client/PhysicalClient.java#L15) declares `magazineUseHeld`, `cylinderUse` and `cylinderTrigger`. [Release and reset](../src/main/java/dev/visorcompat/tacz/client/PhysicalClient.java#L69) clear the general holds but omit these flags. A local probe set only these flags and called the real `PhysicalClient.reset()`. All three remained true.

The [input dispatcher](../src/main/java/dev/visorcompat/tacz/client/ClientControls.java#L86) returns early with a GUI open. After a missed release, [later matching releases](../src/main/java/dev/visorcompat/tacz/client/PhysicalClient.java#L127) can be consumed even after changing items. This warrants a focused regression test. It does not prove that this caused an earlier mining report.

**Change and verify.** Give each claimed press one cancellation path on focus loss, screen entry, slot change, logout and mode change. Distinguish a canceled owner from an active one. Check both a late release and a new press/release on a normal tool. Visor must receive the entire new input pair.

## Gameplay integration and compatibility

### 5. Mode commands disagree with the menu • Source

[The mode resolver and menu](../src/main/java/dev/visorcompat/tacz/client/CompatSettings.java#L57) prioritize `ADVANCED` and update both flags in `setHandlingMode`. [Both commands](../src/main/java/dev/visorcompat/tacz/client/CompatSettings.java#L245) change only `PHYSICAL`. From Advanced, either command leaves `ADVANCED=true` while displaying a success message for the requested mode. The commands also skip the menu's full reset. The generated Fabric client retains the same logic.

**Change and verify.** Route commands through the existing setter and derive the confirmation from the resulting mode. Cover all three starting modes, both command destinations, server sync and restart. Until fixed, use the menu for mode comparisons.

### 6. Same-profile replacement can transfer an old press • Risk

[DualClient.tick](../src/main/java/dev/visorcompat/tacz/client/DualClient.java#L165) detects changes by slot and profile key. [DualPhysicalClient.stillOwned](../src/main/java/dev/visorcompat/tacz/client/DualPhysicalClient.java#L44) checks the two slot numbers, hand and key. [ServerDual.receive](../src/main/java/dev/visorcompat/tacz/server/ServerDual.java#L66) correctly recognizes a new stack object. However, [DualPhysicalServer.tick](../src/main/java/dev/visorcompat/tacz/server/DualPhysicalServer.java#L64) creates a fresh session with `down=false`. A still-high input can appear to be a new press on the replacement when the context is eligible.

The existing identity check protects the old transaction. It cannot establish that a new input edge occurred. Ordinary inventory screens may mask this by clearing input first. Reproduce with a same-slot, same-profile server-side replacement while the button remains held and no screen opens. Check delayed HUD and feedback separately.

**Change and verify.** Require a fresh release after a replacement during an active claim, or bind the claim to a server-side generation. Avoid resetting on every client stack object change because a routine inventory update can replace an object. Verify normal count updates keep a valid interaction alive.

### 7. Dual observer rendering skips the catalog compatibility check • Source

[RemoteGuns.state](../src/main/java/dev/visorcompat/tacz/client/RemoteGuns.java#L30) checks the sender's catalog digest. [DualNetwork.Visual](../src/main/java/dev/visorcompat/tacz/network/DualNetwork.java#L13) has no digest. [DualRemote.receive and replaces](../src/main/java/dev/visorcompat/tacz/client/DualRemote.java#L22) accept snapshots with valid calibration, then use the observer's local profile. A flat observer with different TOML can therefore replace native rendering using different geometry. This does not establish why a particular model appeared above the avatar.

**Change and verify.** Gate dual snapshots and native-model suppression on confirmed catalog agreement. Prefer the existing connection-level acknowledgment if it can represent pending, accepted and rejected states. Clear stale snapshots on rejection. Test matching and mismatched observers and transition back to single, with the same item in each hand.

### 8. Reload calibration omits two cached files • Source

[CompatSettings.reloadCalibration](../src/main/java/dev/visorcompat/tacz/client/CompatSettings.java#L166) reloads the single holster store. [DualHolsterStore](../src/main/java/dev/visorcompat/tacz/client/DualHolsterStore.java#L13) and [FourMountStore](../src/main/java/dev/visorcompat/tacz/client/FourMountStore.java#L12) only load once. Their data and failure flags remain cached even if the user fixes a file and requests reload. Other stores are swapped sequentially, so a late parse failure can leave a mixed configuration.

**Change and verify.** Give all supported stores a common read, validate and publish path. Explicitly list which data was reloaded. Warm both caches, edit the files externally, reload, then repeat with one invalid file followed by a corrected file. Keep active edits intact.

## Performance and build maintenance

### 9. Dual sends full calibration data even when nothing changed • Measured payload size

[DualClient.tick](../src/main/java/dev/visorcompat/tacz/client/DualClient.java#L183) sends two [calibrations](../src/main/java/dev/visorcompat/tacz/network/CalibrationCodec.java#L5) per input. [ServerDual.broadcast](../src/main/java/dev/visorcompat/tacz/server/ServerDual.java#L151) sends two more to each tracking observer. The [visual encoder](../src/main/java/dev/visorcompat/tacz/network/DualNetwork.java#L33) includes both item stacks. The [Fabric 1.21.1 transport](../fabric/1.21.1/src/main/java/dev/visorcompat/tacz/fabric/network/SimpleChannel.java) encodes and copies the message for each eligible player.

The production codec wrote **237 bytes** to a fresh buffer. At 20 updates per second, the two calibration fields alone account for 9,480 bytes/s upstream per active sender and another 9,480 bytes/s per observer of that sender. Ten active players all tracking each other would serialize 853,200 bytes/s of outbound calibration fields. This arithmetic excludes stacks, poses and framing. It is a pre-compression estimate, not a bandwidth or frame-time benchmark.

**Change and verify.** Send static data on first observation, binding change and calibration revision. Send compact pose and input updates at their current cadence. Preserve held-state heartbeats, one-shot events and timeout behavior. Support late observers and a full resync before removing the old packet format. Measure actual encoded sizes, CPU time and allocation rates under identical player counts.

### 10. Idle players perform repeated inventory work • Source

[ServerEvents.tick](../src/main/java/dev/visorcompat/tacz/server/ServerEvents.java#L73) visits every main inventory stack, including non-VR players. [ServerJams.read](../src/main/java/dev/visorcompat/tacz/server/ServerJams.java#L10) tests for any tag and attempts enum conversion even when its own key is absent. For a tagged item without that key, the empty string takes the exception path. For eligible tagged items outside Physical, nine removals are attempted per tick. The [1.21.1 adapter](../ports/minecraft-1.21.1.gradle#L102) translates each into a separate component update.

[TacticalServer.tick](../src/main/java/dev/visorcompat/tacz/server/TacticalServer.java#L97) can scan the inventory again during normal inactive play. [DualPhysicalServer.clear](../src/main/java/dev/visorcompat/tacz/server/DualPhysicalServer.java#L143) also scans on inactive physical ticks within dual. There is no measured TPS regression from this review.

**Change and verify.** Check for the relevant keys before parsing. Batch actual removals into one data update per changed stack. Prefer transition and inventory-change recovery with a low-frequency reconciliation pass for newly acquired items. Preserve login, logout, mode changes, item pickup and uninstall behavior. Compare identical tagged inventories in flat, Button and Physical modes.

### 11. A legacy validator crashes and build documentation points to old outputs • Reproduced and source

Running [verify-pistol-assets.py](../scripts/verify-pistol-assets.py#L22) from the repository root failed with `IndexError`. It splits Java source on constructors removed when [PistolProfiles](../src/main/java/dev/visorcompat/tacz/PistolProfiles.java#L12) began delegating to TOML. The current [catalog audit](../scripts/audit-gun-profiles.py) reported 70 profiles with zero errors against the local pack. The old script also checks historical fixture fields, so establish which checks still matter before deleting it.

[BUILDING.md](BUILDING.md#L3) describes older, split versions even though all four build scripts currently use `0.14.2-alpha.6`. The released version and a local build may legitimately differ. [Build-Minecraft121.ps1](../scripts/Build-Minecraft121.ps1#L30) lists every JAR in each historical output folder. [Build-All.ps1](../scripts/Build-All.ps1#L54) already uses a specific exported artifact.

**Change and verify.** Use the exported artifact metadata for both scripts, show the exact JAR and checksum for each target, and test with an extra historical JAR in the directory. Replace the stale validator with a catalog-based check, or mark it as historical. No historical files need deletion.

## Architectural judgments

| Keep or change | Reason and next boundary |
| --- | --- |
| Keep server-owned, item-bound sessions | Slot plus object identity protects an in-flight operation. Extend input ownership across replacement and recovery. Do not introduce new per-item state machines for each display. |
| Keep TOML for profile data and tested route selection | The catalog and fallback tests provide a practical compatibility boundary. A passing asset audit does not validate a new interaction route. |
| Keep separate loader builds for now | Forge, Fabric and NeoForge have distinct toolchains. The costly part is transforming Java source through exact text matches. There are 106 literal calls to `.replace` or `.replaceAll` across the three source generators and shared 1.21.1 transformation script. This counts call sites, not independent bugs. |
| Move loader differences behind narrow adapters | Start with item data, events and networking. Keep behavior and tests shared. Require expected replacements to match until each adapter is moved. Add one packaged startup check per loader. Existing migration checks already catch some unsafe translations. |
| Simplify code touched by fixes | In the 196 shared integration files, 178 lines exceed 250 characters. Splitting input dispatch and persistence into named operations with explicit failure results would make ownership errors easier to review. Avoid a repository-wide formatting change mixed with gameplay patches. |

The most valuable missing coverage is the sequence across components. The existing [session tests](../src/test/java/dev/visorcompat/tacz/server/PhysicalItemSessionTest.java) and [ownership tests](../src/test/java/dev/visorcompat/tacz/HandOwnershipTest.java) are useful. Add tests that go through the command handler, a failed multi-file save, menu cancellation followed by ordinary input, a slot replacement between packets and an observer joining with different profiles.

## Verification and coverage

The review inventoried 356 tracked Java files and 24 Gradle files. It traced client input, single and dual sessions, server cleanup, profile selection, configuration stores, observer rendering, packet formats, generated loader sources and release tooling. It sampled rendering and mixin paths. It did not audit each dependency, each model-specific behavior or every Java file line by line.

| Check | Result |
| --- | --- |
| Forge 1.20.1 | 371 tests passed |
| Fabric 1.20.1 | 371 tests passed |
| Fabric 1.21.1 | 371 tests passed |
| NeoForge 1.21.1 | 372 tests passed |
| Fabric 26.2 development harness | 44 tests passed and API probe task satisfied. The JAR task is disabled. |
| Shared 1.21.1 migration | Passed, 58 persisted component mutation sites |
| Python tooling | 5 catalog tests and 11 experimental schema/inspection tests passed. The standalone legacy validator failed separately. |
| Bundled data | All 70 profile keys have calibration and holster defaults. Existing alpha.6 JARs matched their manifest hashes. All declared mixin classes and the four compared profile/default files were present and matched the expected names or contents. |

The four shipping suites share most tests. Counts are per target. Gradle's test tasks were explicitly rerun after the first invocation returned up-to-date. The 26.2 offline run lacked cached dependencies and passed after normal dependency resolution. Existing JAR inspection did not launch Minecraft. No headset, multiplayer, production server, timing or stereo acceptance was performed.

### Recheck commands

Use the appropriate project JDK from the [build guide](BUILDING.md). The last command writes audit output under the ignored build directory.

```powershell
.\gradlew.bat -p forge/1.20.1 test --rerun --offline --max-workers=2
.\gradlew.bat -p fabric/1.20.1 test --rerun --offline --max-workers=2
.\gradlew.bat -p fabric/1.21.1 test --rerun --offline --max-workers=2
.\gradlew.bat -p neoforge/1.21.1 test --rerun --offline --max-workers=2
.\gradlew.bat -p ports validateMigration --offline
.\fabric\26.2\gradlew.bat -p fabric/26.2 check test --rerun --max-workers=2
python -B -m unittest discover -s scripts -p 'test_*.py'
python -B -m unittest discover -s experiments/profile-v1 -p 'test_*.py'
python -B scripts/audit-gun-profiles.py build/tacz120-default-pack.zip --output build/review-profile-audit
```

## Suggested work order

1. Add failing regressions for recovery, two-file save and persisted overrides. Fix those without changing packet format or normalizing existing personal profiles.
2. Unify menu and command transitions, reset flags and reload behavior. Check the same-slot replacement scenario before widening dual support.
3. Address remote compatibility and packet redundancy together. Benchmark idle inventory work separately.
4. Review the remaining mixins against packaged runtime methods, resource reload and per-eye state restoration, then continue loader extraction one boundary at a time.
