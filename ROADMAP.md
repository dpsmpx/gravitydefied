# Development roadmap

Updated: 2026-12-03

This roadmap concerns the independent dpsmpx Android fork. Preserve the classic physics, offline play, existing records, user tracks and upstream attribution. Experimental modes must not contaminate standard records, unlocks or competitive ghosts. Features are planned, not promises of release dates.

## Priority — User-reported gameplay regressions (2026-12-03)
- [x] Perspective shadows v1: render-time bike footprint, binary-search terrain segments, clamp to real track/viewport, midpoint vertical projection consistent with bike, shared guarded perspective projection and correct visible end connector; no collision geometry edits. Deterministic host tests.
- [ ] Perspective shadow device regression: compare slopes, jumps, wheelies, crashes, start/finish edges, look-ahead and all viewport presets with perspective/shadows toggles.
- [x] Gameplay stall remediation v1: remove nested goalLoop and fatal-crash sleep; monotonic one-shot finish presentation in the main loop, skip to result on pause/back/fatal collision, no post-menu accumulator catch-up, freeze outcome clock before persistence, transfer completed replay frame ownership without deep copying; host transition regression. Fatal crashes retry immediately rather than holding a frozen pose.
- [x] Gameplay stall remediation v2a: bounded FIFO replay I/O worker for compression, atomic writes and ghost/library reads, latest-request cancellation, reset invalidation under disk lock, fixed directory capture, and generation-guarded ghost publication. Queue overload skips optional replay storage with a diagnostic rather than blocking gameplay; scores/statistics remain synchronous and independent.
- [x] Gameplay stall diagnostics: rate-limited GDPerf Logcat warnings for gameplay draw duration >=32 ms, draw gaps >=50 ms, physics steps, outcome persistence and menu preparation >=30 ms; request next draw on vsync instead of unpaced invalidation.
- [x] Gameplay stall remediation v2c: remove both explicit GC requests from normal finish result preparation; avoid SQLite score updates for nonqualifying runs without changing unlock/progress handling, add independent rate-limited GDPerf timing for score lookup, score update and progress write; host ranking and source-contract tests.
- [x] Gameplay stall remediation v2d: high-score lookup is read-only even for unplayed tracks; first qualifying result inserts a populated row once rather than creating an empty row then updating it. Confirmation re-reads current scores by captured pack/group/track under the storage lock; nonqualifying runs still skip writes. Existing schema/index and empty legacy rows remain compatible; host SQLite model and source contract.
- [x] Gameplay stall remediation v2e: lazily build selector submenus on first open, reuse unchanged labels and refresh selection/navigation, invalidate changed groups and ignore stale item callbacks; update only the changed lock range. Conditional SQLite progress update skips unchanged rows using current stored values (no cache or migration), identical string preference writes skipped; host source and SQLite contract coverage.
- [x] Gameplay stall remediation v2f: replace front terrain start scan with the existing clamped binary search (same first-segment semantics, tested against classic scan up to 16,384 points); cache immutable viewport by normalized mode/dimensions; reuse sprite bounds and use primitive Canvas arc/layer bounds, remove unused rider sprite index arithmetic. Rendering only, no physics or scoring changes; device visual/performance regression pending.
- [x] Gameplay stall remediation v2g: single-ghost rendering passes an explicit reusable scratch pose and false outcome flags through bike drawing helpers, never swaps live player pose or crash/finish flags; remove unused wheel scratch writes. Caller-owned interpolation buffer for all gameplay ghosts, same binary brackets and interpolation as existing replay API; Canvas/paint restoration on errors. Shared style/league/lean inputs remain as before; host pose and source-contract tests, device regression pending.
- [x] Gameplay stall remediation v2h: publish crash/lean/league/wheel radius alongside pose under the existing buffer lock (including reset); copy render metadata once per frame, snapshot sprite flags separately, use frame crash for progress and rendering; clarify m_UZ is bike sprite style, not race finish. Reuse HUD timer char buffer preserving locale digits and centisecond format, one elapsed sample per frame, cache keyboard world offset. Source and host formatting tests; no clock or physics algorithm change, device regression pending.
- [x] Gameplay stall remediation v2i: single synchronized monotonic attempt clock based on Android elapsedRealtime, idempotent pause/resume and first freeze, atomic reset/training restart, arcade recovery unfreeze; HUD/replay/statistics use the same elapsed milliseconds. Speedrun split crossing uses the same post-physics timestamp rather than a later post-replay sample. Legacy menu wall-time bookkeeping and persistent formats unchanged. Host clock and integration contract tests; device lifecycle/timing regression pending.
- [ ] Gameplay stall remediation v2b: collect GDPerf and profile menu/database work on device; verify repeated finishes, pause/back, retries, training/arcade/editor/speedrun, one-time records, replay queue pressure and lifecycle events. User-reported stalls remain open until device verification.

## Phase 1 — Local gameplay and progression
- [x] Persistent local player statistics v1: attempts, crashes, finishes, abandoned attempts, elapsed racing time and best completed time; English/Russian statistics screen.
- [x] Statistics v2: normal-mode per-track counters, unique completed track identities, read-only simulation telemetry (world-unit distance/speed/jumps, estimated air/wheelie time, landed flips and single-wheel landings), localized screens; v1 counters preserved.
- [x] Statistics v3a: isolated local training attempt/outcome/time, checkpoint and restore counters, speedrun session/start/terminal summary, completed-track/crash/time counters, dedicated RU/EN mode statistics submenu; no arcade/editor or classic competitive data mixing. No retroactive reconstruction; process termination may leave an unfinished start count.
- [ ] Statistics v3b: device lifecycle and checkpoint/speedrun regression; validate telemetry thresholds on device, optional provenance-safe historical reconstruction.
- [x] Training mode v1: one replaceable in-memory physics checkpoint, manual/automatic retry, full restart, dedicated result screen and visible training status; unlocked tracks/leagues only, no standard records, unlocks, ghosts or competitive statistics.
- [ ] Training device regression: verify checkpoint round-trip on jumps, slopes, wheelies, crashes, pause/resume and track/league changes; consider multiple checkpoints and training-only statistics.
- [x] Speedrun v1: sequential runs across all tracks of the selected difficulty group, cumulative monotonic time including crashes/retries, pause exclusion, splits, abort and separate local best times keyed by pack content/group/league/rules.
- [x] Speedrun v2a: four isolated group/whole-pack and normal/no-crash categories; whole pack requires every nonempty group unlocked, ordered cross-group route, first crash ends no-crash session, same-category explicit restart, best cumulative splits persisted with total and compared against pre-run reference. Existing ordinary group best totals remain compatible; old totals without splits cannot provide split comparison.
- [x] Speedrun v2c: dedicated 12-row paged split viewer for all completed tracks with group/track indices, individual and cumulative times, previous-best delta when available, bounded presentation snapshots and host coverage beyond 200 tracks; no scoring or persistence changes.
- [ ] Speedrun v2b: device regression across group transitions, no-crash result/restart/abort, pause/back and legacy records; verify paged split viewer for large packs.
- [x] Achievements v1: eight local counter-based achievements and progress display; normal runs only, derived from persisted statistics.
- [x] Achievements v2a: 16 shared threshold definitions (8 legacy + 8 new), persistent current/best consecutive normal finishes, reset on crash/abandon/interrupted attempt, one-time in-app threshold-crossing notifications without retroactive notification spam, RU/EN progress and streak display; excludes training/speedrun/arcade/editor. Existing counters retained.
- [ ] Achievements v2b: device verification of streak lifecycle, multiple simultaneous unlocks, Toast visibility and telemetry-dependent thresholds; old consecutive streaks cannot be reconstructed.

## Phase 2 — Tracks, replays and controls
- [x] Track browser v1: active-pack search, difficulty and completion filters, favorites, recent history, name/order/recent/best-time sorting, random unlocked selection, virtualized list; preserves unlocks.
- [x] Track browser v2a: all installed packs (excluding archived), asynchronous bounded inspection, pack/name/difficulty and existing progress filters, per-record canonical SHA-256 and terrain length, length sorting, safe cross-pack selection with rechecked unlock and geometry identity; old favorite/statistics keys preserved.
- [x] Track browser v2b: versioned derived geometry cache keyed by SHA-256 of exact source MRG bytes, bounded binary format, atomic replacement, corruption fallback and size/count eviction; fresh unlock and statistics state remains separate.
- [x] Track browser v2c: new statistics, favorites and recents use canonical pre-extension track geometry SHA-256 scoped to installed pack and difficulty; old positional data remains readable separately, never blindly assigned to current geometry. Unique completions shown as conservative lower bound (max of legacy and geometry counts), separate counts retained. Unverified tracks contribute to global statistics only. Duplicate geometry within one pack/group shares history by design.
- [ ] Historical reconciliation: optional explicit legacy favorite reattachment/review, no automatic transfer of old times without provenance; device layout/accessibility, cross-pack restart and large-library regression.
- [x] Advanced ghosts v1: off, best recorded finish and previous attempt (finish/crash/abandon), separate atomic replay slots per track geometry/league/rules, bounded v2 codec and tests. Legacy v1 files retained but not activated without compatibility metadata.
- [x] Imported ghost slot: portable v2 replay import by matching geometry, league and rules, separate from local best/last slots.
- [x] Advanced ghosts v2a: simultaneous best/last/imported mode, one cancellable queued load, retained budget 240000 frames (priority best/last/imported), separate colored lightweight outlines in multi mode and existing sprites in single mode, first-passage reference index and furthest-observed player X delta (no extrapolation, no false improvement on backtracking). Reference priority best/last/imported. Host regression.
- [ ] Advanced ghosts v2b: device rendering, frame pacing, HUD overlap, comparison precision and memory checks; delta is approximate render-sampled horizontal progress rather than official split timing.
- [x] Replay viewer v1: read-only schematic 2D pose playback, following camera, seek, play/pause, 0.5/1/2x speeds; SAF import/export with bounded input and isolated imported slot.
- [x] Replay viewer v2a: isolated original wheel/rider sprite preview with schematic fallback, five playback rates, previous/next recorded timestamp navigation using binary search, pause on activity pause or lost window focus, dismiss and unregister callbacks on destroy, no engine state writes. Sprite articulation is approximate because v2 recordings do not store all animation state.
- [ ] Replay viewer v2b: device sprite alignment, lifecycle, large-file UI and memory regression; exact original articulation would require a separately versioned recording format.
- [x] Touch input foundation: pointer ownership, shared-key reference semantics, batched move, cancellation and lifecycle cleanup; host regression test. Device multitouch validation remains pending.
- [x] Touch control editor v1: gameplay-only size, opacity, width and horizontal alignment; classic/compact/left-aligned presets, transactional preview and versioned persistence. Menu keyboard unchanged.
- [x] Touch control editor v2: visual spacing, vertical lift, individual visibility with active invisible hit zones, v1-to-v2 profile migration and preview. Existing global vibration switch retained.
- [ ] Touch control editor device regression: verify hit alignment, invisible zones and menu navigation on phones/tablets. Separate portrait/landscape profiles deferred until landscape support is validated (manifest is portrait-only).
- [x] Digital physical keyboard/gamepad v1: number row/numpad, arrows/WASD, space/enter and digital controller buttons; shared touch/hardware ownership, device removal and focus cleanup, host regression test. Mapping follows selected classic keyset.
- [x] Optional left analog stick support: gameplay-only digital conversion to classic keys 2/4/6/8, persisted opt-in, dead-zone hysteresis and neutral re-arm after lifecycle/device changes; per-device axis ownership merged with existing touch and digital buttons; host tests.
- [ ] Physical controls device regression: real keyboard, gamepad D-pad/buttons/stick, diagonal input, simultaneous touch and disconnect; configurable bindings and other axes remain optional future work.
- [x] Optional tilt steering v1: foreground gameplay-only gravity/accelerometer subscription, stable neutral calibration on entry/resume, filtered horizontal tilt with hysteresis and invalid/stale sample release, screen rotation remapping, lean keys matched to all three classic keysets, independent ownership alongside touch/gamepad; persisted default-off RU/EN option and host regression.
- [ ] Tilt device regression: verify direction and neutral calibration in portrait on phones/tablets, all keysets, simultaneous touch/gamepad, lifecycle and sensor availability; tune sensitivity from device feedback.
- [x] Classic viewport v1: optional fixed reference world width (240/320/400 units), uniform aspect-preserving render transform, world/ghost/culling consistency, unscaled HUD and existing look-ahead/perspective switches. Adaptive default preserved.
- [ ] Camera device regression: check track clipping, sprite/ghost alignment, look-ahead, HUD and different screen ratios at all scales.
- [x] Visual presets v1: classic default, dark and high contrast, semantic palette, main menu, gameplay primitives/HUD, touch keys, native dark dialogs, editor/replay canvas, persisted choice with explicit restart and host contrast test.
- [ ] Visual device regression: sprite contrast, bitmap menu icons, rich-text help, all dialogs, system bars and preset switching; per-preset native widget accent refinement.

## Phase 3 — Editor and optional arcade modes
- [x] Editor history v1: bounded 32-step undo/redo of point and marker edits, one entry per drag, cancellation rollback, tap-only add/delete, pinch isolation, coordinate/point limits and fit redraw; host history test.
- [x] Editor improvements v2: range anchor, cross-track clipboard within the editor controller, paste with suffix shift, horizontal/vertical mirror, bounded translation, grid snapping, editable marker heights, exact geometry duplicate warning within working pack and structural validation. Existing name/author/difficulty metadata retained.
- [x] Editor test mode v1: temporary in-memory geometry, original loader/league restored on return, dedicated pause/result screens, training-mode isolation plus explicit recent-track guard; structural and heuristic warnings, not solvability proof.
- [x] Editor save safety: save as a separate pack by default, explicit destructive overwrite warning, use-pack saves current draft as a copy, same-directory replacement without deleting the original first.
- [x] Editor random-track generator: deterministic seed, bounded rolling geometry, undoable replacement and confirmation.
- [ ] Editor device regression: gestures, all transforms, MRG round trip, test finish/crash/pause/return, verify no record/statistics/recent/ghost/progression mutation; pack-wide duplicate index performance optional refinement.
- [x] Arcade v1: session-only 0.5/1/1.5/2x speed with unchanged integrator step, optional crash recovery by consuming recent valid checkpoints, dedicated pause/result/HUD, no normal records, stats, ghosts, unlocks or recents. Recovery is not literal collision immunity.
- [ ] Arcade device regression and optional true invulnerability physics design; verify speed, crash recovery, pause/restart and progression isolation.
- [x] Random arcade tracks v1: session-only seeded rolling terrain using editor generator, selected unlocked league and arcade rules, visible seed, same-track restart and game-thread restoration of original geometry/league on exit; generator regression over 257 seeds.
- [x] Random arcade v2: explicit signed 64-bit seed, shuffle, easy/medium/hard generation profiles and visible difficulty/seed in results; medium preserves v1 geometry; host tests cover 771 profile/seed combinations plus extreme seeds.
- [ ] Random arcade device regression: start/finish/crash/restart/exit, all three profiles, original pack restoration and actual rideability.

## Phase 4 — Optional community features
- [x] Offline MRG transfer v1: bounded 16 MiB input, three/four-group header parser, offset/record/coordinate checks before install, raw byte-preserving SAF export for installed and bundled packs, localized result and filename prefill; host malformed-file regression.
- [x] MRG network recovery v1: explicit bounded HTTPS redirects on GDTR hosts, timeouts, cancellation cleanup, validate before install, opt-in Wheelie mirror pinned to a Git commit with 996 indexed blob checksums and size verification; independent manual GDmod archive/import fallback. Live redirect destination and device verification remain pending.
- [x] Actual HTTPS source probes: GDTR redirects to HTTP static.gdtr.net/tracks; explicit upgrade to HTTPS confirmed, Wheelie raw and GDmod HTTPS MRG samples validated. Strict record-boundary validation rejects some legacy files.
- [x] Unified verified catalog v1: actual downloads of 3,037 discovered candidates across three sources; 2,426 validated source files grouped into 850 unique geometry identities (760 multi-source), searchable offline index, direct verified installation and installed-content deduplication. Generated index and report committed after APK build and host tests.
- [ ] Catalog device regression and legacy compatibility: test source filters, searches, install from each source, cancellation and duplicate preservation; review 611 rejected source files without relaxing record safety; GDmod lists 1,049 packs but 1,045 distinct IDs were discoverable.
- [x] Offline pack management v2a: metadata-only name/author edits for non-default installed packs, bounded validated draft export with private snapshot and SAF recreation token, read-only installed-geometry duplicate audit; no deletion, progress reset or MRG rewrite for metadata changes.
- [x] Offline pack management v2b: reversible local archive with schema v3 migration, same-ID restoration, archived MRG export, active/default protection, archived geometry deduplication and active-only catalog queries; no file/record/replay deletion and no storage reclamation.
- [ ] Offline pack device regression: v2-to-v3 DB upgrade, archive/restore and progress continuity, draft export cancellation, metadata edits and duplicate detection. Optional explicit permanent purge and portable full-progress backup require separate design.
- [ ] Optional catalog of authorized community tracks, submission, moderation, provenance and versioning.
- [ ] Optional leaderboards, shared replays, daily tracks and profiles; explicit opt-in, offline fallback, anti-cheat/replay verification, privacy and operating-cost review.
- [ ] Consider asynchronous challenges and live 1v1 only after the offline and competitive foundations are stable.
- [ ] Evaluate desktop portability independently; avoid making Android depend on a new platform.

## Release engineering
- [x] Separate debug CI artifacts from signed release distribution; master-only signing workflow, temporary private keystore, all four secret names, APK signature/alignment verification, checksum and explicit optional prerelease publication.
- [x] First signed master workflow succeeded (2026-12-03, run 47175480609); signed APK artifact available.
- [ ] Verify device installation/update compatibility with existing user data and signing certificate; manage versionCode/versionName before distribution.

## Acceptance criteria
Each change should preserve normal-mode behavior unless explicitly specified, handle pause/restart/track changes, be localized (EN/RU), persist versioned data safely, build in CI, and have targeted regression checks. Device testing is required for input, rendering and physics behavior. Do not copy third-party proprietary assets or services without permission.

## Community input
Direct upstream reports:
- [Dark theme](https://github.com/evgenyzinoviev/gravitydefied/issues/2)
- [Alternative controls](https://github.com/evgenyzinoviev/gravitydefied/issues/3)
- [Desktop/J2ME portability](https://github.com/evgenyzinoviev/gravitydefied/issues/8)
- [Mod download failure](https://github.com/evgenyzinoviev/gravitydefied/issues/9)
- [Distribution/modern Android compatibility](https://github.com/evgenyzinoviev/gravitydefied/issues/10)
- [Map installation usability](https://github.com/evgenyzinoviev/gravitydefied/issues/11)

Additional ideas from earlier community research and product design are proposals, not measured vote counts:
- [4PDA discussion](https://4pda.to/forum/index.php?showtopic=579989)
- [Community track archive](https://gdmod.ru/tracks/)
- [Browser implementation help](https://gravity.atmel-tech.com/help)
