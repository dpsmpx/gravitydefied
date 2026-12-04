# Device regression and stall diagnosis

Host CI verifies code and synthetic contracts, not actual frame pacing. Use a disposable device profile or test installation. **Do not run destructive reset on your primary progress.** Before distribution verify signing/update compatibility separately.

## Capture

Install the intended build, note its commit, Android version, device and refresh rate. With USB debugging enabled and ADB available, start capture before testing:

```sh
adb logcat -v threadtime -s GDPerf:W '*:S' > gdperf.log
```

Stop with Ctrl+C after each scenario; keep files separately. Run:

```sh
python3 tools/gdperf_summary.py gdperf.log
```

Only allowlisted timing labels and numeric aggregates are printed. Do not send unfiltered logcat. Diagnostics report slow samples with per-stream rate limiting; no samples does not certify performance, and sample means are not full-frame averages. Menu/background focus boundaries are excluded from frame-gap sampling. Preparation timings cover work on the menu worker; publication timings cover main-thread replacement. They are not end-to-end tap latency. Menu preparation types: 0 initial, 1 pause, 2 classic finish, 3 training/arcade/editor result, 4 Speedrun result. Each type, outcome, restore operation and pack/reset/settings transition has a separate rate-limit slot, so alternating operations do not suppress each other's first slow sample.

## Regression matrix

| ID | Scenario | Expected |
|---|---|---|
| FIN-01 | Finish classic track ten times, alternate retry/next/back | No hang; correct frozen time, one record per qualifying result |
| FIN-02 | Pause/back at finish, then background and resume | Results appear once; no elapsed-time jump or stuck finish animation |
| FIN-03 | Repeat crash and restart, with all ghost modes | Inputs responsive, replay queue bounded, correct records |
| SPD-01 | Speedrun across group boundary; pause while next track loads | No duplicate split, correct pause-excluded clock and transition |
| GHOST-PARTIAL-01 | On an uncompleted track with Best ghost enabled, crash, retry, reach farther, reach the same X sooner, backtrack, abandon, then finish and retry; test another league | Best ghost plays before first finish, farther X wins then earlier first passage; finish always replaces partial; slower finish/crash never replaces best finish; LAST/imported and league identity remain separate |
| SHD-01 | Ride flat terrain, slopes in both directions, jumps, wheelies, crashes, start/finish with perspective/shadows and each viewport | Shadow lies at the midpoint of the visible front/back terrain edges with no fixed height bias; no collision changes; visually verify on device |
| SET-01 | Change EN/RU and classic/dark/contrast from main and paused race repeatedly | Same Activity, no splash, preserved paused race and working back/controls |
| PACK-01 | Switch original/custom pack, choose track cross-pack from catalog, return | Correct track and league, outgoing progress retained, no splash |
| PACK-02 | Edit active disposable pack, save, return to play | Updated geometry, no old selectors/records restored; existing editor overwrite rules apply |
| PACK-03 | Attempt damaged or unavailable disposable pack | Error; previous valid pack still playable, or explicit recovery gate |
| LIST-01 | Open installed/legacy catalog, rapidly enter details/back, sort/retry offline | No stale rows, duplicate pages, leaked dialogs or blocked unrelated operations |
| RESET-01 | Full reset from a disposable profile with edited original and archived/custom packs | Settings/default geometry and classic records reset; installed packs and unrelated statistics retained |
| RESET-02 | Interrupt confirmed reset by force-stopping disposable profile; reopen | Pending reset resumes if persisted, no old progress rewritten |
| NO-GEN-01 | Open Play, arcade, map editor and track browser in RU/EN; create/edit a track manually, run editor test and existing-track arcade; select a random unlocked existing track | No generation/seed/terrain-profile controls; manual editor, saved packs and random existing-track selection unchanged |
| MODE-01 | Training checkpoint, existing-track arcade, editor test, speedrun | No classic records or unlock contamination |
| READ-01 | Open track statistics, high scores and achievements; navigate away quickly and start a race or switch packs | No obsolete results, latest screen loads, game-thread mailbox is not occupied by browsing; storage lock contention may remain |
| EDIT-MEM-01 | On dense 32767-point track zoom out/in, select ranges, compare ordinary/selected handles and crossing segments; commit 40 edits, undo/redo, cancel drag | Same geometry and history depth, no missing handles, compact retained snapshot payload, no batch allocation per frame; compare visual parity and GDPerf/heap |
| EDIT-DRAW-01 | Edit long tracks up to 32767 points, pan/zoom, hit test near viewport edges, tap without movement, drag/cancel/pinch, undo/redo marker/geometry edits; open nonmonotonic legacy geometry | No missing crossing segments or visible points, same hit selection and history semantics, no snapshot on unchanged tap, fallback remains usable; compare frame/GC timing |
| MOD-OFFLINE-01 | Build full offline APK in maintainer CI, verify exact asset set/checksums and mod-bundle-size.json; enable airplane mode, open mod library, choose a new pack, switch back to an existing pack with scores, select an archived duplicate | No network request or Activity restart; one selected MRG materialized; existing scores/ghosts preserved; archived duplicate not silently restored; actual APK size reported. Cancel during duplicate scan and installation; no late navigation or duplicate install. Edit an installed pack and reselect the original; current geometry, not stale metadata, determines reuse |
| EDIT-LARGE-01 | Search a large pack for rare/missing names, back out during opening/search, validate duplicate geometry then edit one point and validate again, duplicate tracks with occupied suffixes, tap export repeatedly, save/export dense draft and compare its MRG bytes before/after; profile capture GC; repeatedly copy a single point, paste/mirror/translate dense geometry and undo/redo, validate flat/steep/invalid geometry | Only matching records decoded, obsolete results discarded, fresh exact duplicate status, unique names, one admitted export; compare latency/heap and monitor full snapshot pauses; cancel large pack reads and duplicate scans mid-stream, verify no late result and compare exact pack fingerprints |
| EDIT-MRG-02 | Open a disposable pack containing a dense near-limit track, duplicate it, edit it and reopen; compare geometry and track identity | One initial bounded allocation per decoded record, no repeated point-table growth during ordinary decoding; preserved geometry, no new GC stalls; compare device heap/GC |
| EDIT-MRG-01 | Save and export a large disposable editor pack, reopen and compare track names/geometry/markers, attempt an oversized pack | No extra full encoded-pack retention, valid identical MRG layout; oversized input rejected before output, existing destination safety preserved; compare heap/GC |
| EDIT-PAGE-01 | Open editor pack with thousands of tracks, navigate first/last and group boundary pages, rename/move/add/delete/duplicate tracks, return via hardware Back; page installed list and search results | At most 32 data rows per page, all entries accessible, correct absolute indices and selected track page, no stale page callbacks; compare frame timing/heap |
| EDIT-READ-01 | Open installed editor pack list/large pack/library, search repeatedly, back out during reads, replace Activity, include unavailable pack | No disk decode on UI; only latest valid results, at most 100 library rows, back/retry available, mutable draft not traversed by worker |
| EDIT-SAVE-01 | Save copy, overwrite inactive/active pack, use copy; repeat taps, pause/resume, close app, inject storage failure before/after rename | Encoding/write/SQLite off UI, no duplicate saves, gameplay blocked until active reload, no stale progress overwrite, draft preserved on ordinary reload, failure recoverable without restart |
| LIFE-15 | Open pack A, start metadata/duplicate/archive/download action, navigate to pack B or reopen A; open editor dialog then change draft/screen or rebuild | No stale callback alters a different detail or draft; confirmed writes persist, current list reload reflects storage; ordinary current actions remain functional |
| LIFE-14 | Navigate selectors, edit tracks, open input/grid/confirm dialogs, replace presentation or Activity, archive/install a pack | No callbacks target replacement Activity/controller; ordinary selector locks and editor actions still work; verify keyboard/touch navigation and pack detail behavior |
| LIFE-13 | Recreate Activity while showing statistics, high scores, installed/download packs; change language/palette; use sort dialog during navigation | Correct text/palette/typeface, no stale redraw/scroll or sort action on replacement owner, ordinary list loading and sorting preserved |
| LIFE-12 | Play long replays at all speeds, seek and step frames, toggle sprites, pause/resume and recreate Activity during playback | Same pose at a given timestamp, no stale playback or callbacks, smooth preview; compare GDPerf and allocation/GC behavior on device |
| LIFE-11 | Open replay library on slow storage, navigate away and back, change selected track/league, reopen while geometry is being read, or start gameplay | Menu remains responsive; only the newest still-valid request shows options; no stale results or picker; ordinary view/import/export unchanged |
| LIFE-10 | Open replay library twice, switch pack/menu or recreate Activity during replay reads; tap retry/exit on stale recovery dialog or download fallback | Only current library shows results, no second SAF picker while pending, stale actions ignored, ordinary recovery and replay import/export still work |
| LIFE-09 | Trigger an alert/confirmation, replace menu or recreate/finish Activity before delivery or acknowledgement; complete keyboard log upload during exit; confirm reset normally | No stale dialog or callback targets another owner; normal positive/negative/cancel semantics preserved, reset still works after returning to parent screen; no off-main dialog mutation | 
| LIFE-08 | Rapidly navigate menus, change language/palette, return to gameplay and recreate Activity during queued UI work | Correct title, menu layout and scroll; no stale callbacks on new Activity; no accumulated pre-draw listeners; keyboard visibility matches current state |
| LIFE-07 | Navigate long menus and rapidly switch/recreate Activity; change language and palette | Only selected visible helmet animates, no old Activity selection interference, sprites/fonts decode without old Activity; check frame gap and visual parity |
| LIFE-06 | Recreate Activity or switch packs while old engine is stopping; change league and exercise training checkpoint, Arcade and Speedrun | New engine parameters are independent, replay identity uses owning league, no checkpoint restore across engine/league; verify legacy ride feel; exercise cramped/overlapping collision geometry and ensure bounded recovery rather than hang |
| LIFE-05 | Recreate Activity while original/edited/installed pack is being prepared; verify perspective, shadows, ghost and flag rendering | Each loader reads its captured source; old render view cannot target new Activity commands; independent flags, correct track and shadow identity |
| LIFE-04 | Close or recreate Activity during verified/legacy downloads, installation, archive and MRG export | No stale result dialog on new Activity; temporary download files removed; operations not yet started cancel, admitted mutations finish or fail normally; no new export write after owner loss |
| LIFE-03 | Exit/recreate during startup splash, a blocked menu read, classic commit and pack/reset preparation; repeat exit and explicit restart | No UI wait on game/SQLite workers, no stale old-owner progress save, no double cleanup, explicit restart follows close; verify no leaked worker or database |
| LIFE-02 | Rapidly press navigation/retry and Home/resume during slow finish read/commit, pack switch, reset or score clear; exercise arcade/editor restart after pause | Mandatory transition is not overwritten; no stale restart or permanently blocked menu; resume completes or presents error |
| FIN-07 | Finish qualifying and nonqualifying runs with a slow or fault-injected score lookup, including Home/resume and repeated input | Frozen time/loading visible before lookup finishes; failure offers retry/exit; no progress mutation before successful lookup; correct record confirmation or atomic progress save |
| FIN-06 | In a disposable fault-injected build interrupt/fail after score insert or progression update, then retry or exit; restart app | Both classic SQLite writes roll back together or commit together; no duplicate record on retry after rollback; no teardown save of pending unlocks; nonqualifying finish writes progress only |
| FIN-05 | Finish both ordinary tracks and the final track of an already unlocked league, including a nonqualifying time; inject one progress-write failure in a disposable build | Result actions stay gated until saved; retry does not repeat score or unlock application; progress retained across restart |
| FIN-04 | Confirm a qualifying result repeatedly, including name changes and Home/resume; on a disposable fault-injected build fail score storage once and retry | Exactly one accepted record per confirmation, no premature unlock or result navigation on write failure, result available after successful retry |
| SCORE-01 | In a disposable profile confirm score deletion for one custom pack, repeat input, background/resume, then inspect other packs | Only confirmed pack's classic scores cleared; no repeated action, false success, lost progress or replay deletion |
| LIFE-01 | Home/resume, screen off/on, repeated transitions | No crashes, stuck modal, or stale controls |

For each scenario record PASS/FAIL, exact reproduction steps, perceived stall duration, and corresponding timing summary. Save before/after screenshots for SHD-01. Avoid including private player names or pack contents. Device results remain open until actually measured.

| MOD-ARCHIVE-01 | Build expanded offline APK; inspect report and exhaustive Loader CI; airplane mode, filter All GD Levels, install a new original and merged pack, run/retry a selection, verify existing pack scores survive update | 2,661 unique catalog packs; 69,230 new unique tracks; 107,398 unique including default, no duplicate additions, source filter local-only; all new entries loaded by actual Loader in host CI; physical-device checks remain pending |

## 1.3.1 physical controller / simulation checks (pending device testing)
- [ ] Pair Bluetooth and USB controllers, verify all directions, A/B/X/Y, LB/RB, LT/RT and Start, menu confirm/back, D-pad and stick navigation.
- [ ] Switch touch layouts with gamepad connected; controls stay unchanged. Mix touch and two controllers; unplug while holding and verify release.
- [ ] Verify neutral re-arm after pause, dialog, background and reconnection; analog dead zones and axis aliases.
- [ ] Toggle simulation 2× off/on; new attempt runs 1×/2×, old attempt stays fixed, arcade unaffected; legacy scores and ghosts remain in 2×, 1× separate.

## 1.3.2 display and input checks (physical Android validation pending)
- [ ] Select 0°, 90°, 180°, 270° and auto; rotate during gameplay and paused menus. No Activity restart, no lost progress, no stuck input. Check phone and tablet, including landscape cutout and navigation bar.
- [ ] Verify keypad on/off, menu-only keypad option, hidden compact centered view and expanded full-window view in both portrait and landscape. No hidden keypad hit targets; menu button remains reachable.
- [ ] Verify landscape touch keypad cap, custom width/size/lift, and name-entry buttons when fully hidden.
- [ ] Connect/disconnect Bluetooth/USB gamepads and hardware keyboards while Input settings is open. Verify displayed names, types and VID/PID where available; no duplicate virtual devices.
- [ ] Change settings, reopen app, confirm persistence; full reset restores portrait and original touch controls.
