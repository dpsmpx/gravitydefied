# Gravity Defied – Android port (dpsmpx fork)

**Gravity Defied** is an iconic trial racing mobile game originally developed by Codebrew Software in 2004 for the J2ME platform.

This repository is an **independent community fork of the Android port created and maintained by Gregory Klushnikov and Evgeny Zinoviev**:
[evgenyzinoviev/gravitydefied](https://github.com/evgenyzinoviev/gravitydefied).

The original Android port aimed to preserve the classic J2ME version of Gravity Defied on Android. This fork keeps that codebase as its foundation and adds substantial gameplay, rendering, localization, editor, replay, and Android-specific improvements.

**This is not an official Codebrew Software release and this fork is not presented as the official Gravity Defied Android application.** The original port's README states that its authors were not affiliated with Codebrew Software.

## Changes in this fork

This repository is based on the Android port created and maintained by Gregory Klushnikov and Evgeny Zinoviev. Since the original project, this fork has been substantially extended and modernized by **dpsmpx**.

### Gameplay and simulation
* **Optional 2× simulation:** enabled by default for existing players. Disable it in Options to play at the original 1× speed from the next attempt; classic records, speedruns and replays are kept separate by speed. Arcade retains its selected speed.
* **Display and input settings (1.3.2):** fixed portrait, landscape, reverse portrait, reverse landscape or sensor auto-rotation; unified input settings with live controller identification, total keypad hiding, centered compact gameplay and optional full-window rendering. The pause button remains available when the keypad is hidden.
* **Android gamepad support:** D-pad, left stick, right-stick lean, A/B/X/Y, shoulders, triggers, Start pause, A confirm and B back in menus. Gamepad input is independent of the touch layout and released on disconnection or focus loss.
* **Best-run replays and ghost:** completed runs can be recorded and saved, and the player's best run can be shown as a transparent ghost during subsequent attempts. Replay data is invalidated when the corresponding level/track data changes.
* **Impossible track:** added a final **Impossible** track that combines sections from the original track sets and includes start/finish boundary extensions to keep the course playable.
* **Full track editor:** integrated an in-game editor for creating and editing tracks and level packs.

* **Training mode:** practice unlocked courses with a replaceable checkpoint and automatic retry; training does not affect regular records, ghosts or progress.

* **Speedrun mode:** sequentially complete every track of a difficulty group, with cumulative time, crash count, split results and separate local best times.

* **Player statistics and achievements:** persistent normal-mode totals, per-track counters, estimated physics telemetry and eight local progress-based achievements.

* **Track browser:** browse the active pack with search, difficulty and completion filters, favorites, recent history, sorting and random unlocked track selection.

* **Advanced ghosts:** off, best recorded attempt (furthest progress before the first finish, then fastest finish), previous or imported replay; new replays are isolated by league, actual track geometry and physics rules. Legacy recordings are retained but not selected automatically.

* **Replay library:** watch best, previous and imported recordings in an isolated 2D viewer with seeking and playback speed; import/export v2 files via Android's document picker.

### Community mod library

**Archive expansion (1.3.0):** the maintainer-supplied All_GD_Levels.zip was audited against the actual signed 1.2.0 APK. 1,811 additional normalized packs contain 69,230 new track geometries, yielding 107,398 unique tracks across the full library and default pack. Existing pack assets, identities and progress are preserved. No new geometry duplicates an existing or another added track. See [community import](community-import/README.md) for provenance, conversion and rejection details. The generated expanded catalog is available only in complete offline builds.

* The verified catalog contains **850 unique MRG packs / 44,410 tracks**, deduplicated from 2,426 verified source entries. Its raw unique MRG payload is 8,907,480 bytes.
* Maintainer CI debug APKs and manually triggered signed builds contain the full verified collection; external pull requests and ordinary local builds without the offline flag contain catalog metadata and retain verified on-demand downloads.
* The full offline build includes all catalog geometries as individually compressed APK assets. The game opens and verifies only a selected pack, installs it locally if needed, reuses existing progress, and switches without restarting the Activity. No startup extraction of the entire collection.
* See [MOD_PACKS.md](MOD_PACKS.md) for generation, verification, actual APK size measurement, source attribution and distribution conditions. Full offline assets are generated during authorized builds, not committed to source; the maintainer requested a final signed distribution.

### Android and user interface
* **Russian localization:** added a complete Russian translation alongside English, with an in-game language selector and persistent language preference.
* **Perspective rendering fixes and improvements:** corrected perspective track alignment and vertical positioning so the bike is displayed between the perspective track lines.
* **Android modernization and compatibility fixes:** improved rendering, game/menu transitions, screen layout handling, keyboard/menu behavior, and other Android-specific issues.
* **UI and replay fixes:** fixed various display and state-transition issues, including replay timing on the first track and other rendering inconsistencies.

These changes are maintained as modifications on top of the original Android port rather than as a replacement for the work of its original authors.

## Project status — final edition

Version **1.2.0** was the final planned maintained edition. Active feature development ended by the maintainer's decision on 2026-12-04; version 1.3.0 expanded the community archive; 1.3.1 addresses player requests for classic simulation and gamepad input; 1.3.2 adds orientation and consolidated input/display options. The [roadmap](ROADMAP.md) and [device QA checklist](DEVICE_QA.md) are retained as historical engineering records; unchecked device regressions and optional ideas are not assertions of completed verification. The final signed artifact is published only after CI and signature/bundle verification.

## Development roadmap

See [ROADMAP.md](ROADMAP.md) for planned gameplay, statistics, training, speedrun, replay, editor, controls and community improvements.

# Downloads

## Original Android port

The links in this subsection refer to the **original Android port project**, not to the dpsmpx fork.

* [Google Play](https://play.google.com/store/apps/details?id=org.happysanta.gd). This link and the accompanying historical description are retained from the original port's README.
* The original project's website: [gdtr.net](http://gdtr.net)

## dpsmpx fork

Releases of this fork are published here:

* [GitHub Releases](https://github.com/dpsmpx/gravitydefied/releases)

Source code for the fork is available in this repository.

### Signed builds

Ordinary Android CI uploads a debug APK as an Actions artifact, not a public release. The **Signed Android release** workflow runs only on `master`. It builds an unsigned release, aligns and signs it with repository secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`, verifies the signature and alignment, and uploads the signed APK, SHA-256 checksum and verified bundle size report. Signing credentials are confined to the signing step and the temporary keystore is removed on exit. Run the workflow manually on `master` with `publish` enabled to publish a signed prerelease; otherwise it only produces an artifact. The one-time stable v1.3.2 update is gated on successful Android CI for the exact current master commit and an unused version tag. It starts only after Android CI completes, and independently verifies the signature, complete bundle and all 69,230 new track selections before publication. Subsequent automatic checks skip signing once the tag exists; manual signed builds remain available. Both debug and signed APKs are checked for the exact complete mod bundle; the artifacts include actual compressed payload and APK size reports.

Android updates require the same application ID and signing certificate as the installed APK. Debug or upstream installations signed with a different certificate cannot be upgraded in place. Back up user data before any uninstall; versionCode is maintained separately in `app/build.gradle`.

# Licensing, attribution and third-party rights

## Original Android port

The source project is licensed under the **GNU General Public License v2.0 (GPL-2.0)**. The original port authors are:

* **[Gregory Klushnikov](https://vk.com/grishka)** — idea and the original J2ME-to-Android port.
* **[Evgeny Zinoviev](https://vk.com/ez)** — porting, levels manager, levels API, graphics, and other development.

This fork keeps their attribution and the original project's LICENSE.txt.

## Gravity Defied IP and original game content

The GPL license covers the GPL-licensed software; it does **not** by itself grant ownership of or permission to use third-party trademarks, logos, characters, artwork, level data, or other intellectual property belonging to the original game or other rights holders.

This fork currently retains original Gravity Defied material inherited from the upstream Android port. The repository does **not** claim ownership of that third-party material.

The original port's README states:

* Gravity Defied's original name, logotype, brand, and related rights belong to **Codebrew Software**.
* The Android port authors are not affiliated with Codebrew Software.

Accordingly, the presence of the original game's name, branding, graphics, or level data in this repository should not be interpreted as a statement that **dpsmpx owns those materials or has received a separate trademark/copyright license for them**.

For distribution outside the GPL-covered source-code rights, third-party intellectual-property rights must be considered separately.

## Community-created MRG packs

The catalog identifies each pack's original credited author, source aliases, source IDs, SHA-256 and geometry identity. The sources are:

* [GDTR.net — Mods](https://gdtr.net/levels/), the original Android port community catalog.
* [Wheelie! by MihailPreis](https://github.com/MihailPreis/Wheelie), a GPL-2.0 web port and pinned mirror of the GDTR community collection; see [pinned mirror](https://github.com/MihailPreis/Wheelie/tree/a11ab72e4e83fcd97031145a4bcb4a8985af9e24/mods-src).
* [GDmod.ru — Levels collection](https://gdmod.ru/tracks/), community-created packs and online editor.

The original catalog credits and source references remain in the [catalog](app/src/main/assets/mrg-catalog-v1.tsv). The expansion's archive-level provenance and credits are recorded in [community-import/README.md](community-import/README.md), including the two original 4PDA posts. Individual archive track authors are unknown where no reliable metadata is present. The GPL-2.0 license of the application or Wheelie software is not an assertion that every individual community pack is licensed under GPL or that the maintainers own it. Availability for download and attribution alone do not establish redistribution permission. The [community content notice](MOD_PACKS.md#rights-and-attribution) describes the unresolved rights status and opt-in build procedure. Do not distribute an offline APK containing third-party packs without authorization for that distribution.

## GPL notice for this fork

This repository contains modified versions of GPL-covered source files. The GPLv2 requires preserved license/copyright notices and, for modified files distributed under the license, appropriate notices identifying the modifications and their dates. See [LICENSE.txt](LICENSE.txt) for the full license text.

GPL-covered source code from this fork is intended to remain available under the terms of GPL-2.0.

# Authors

### Fork maintainer

* **dpsmpx** — independent maintainer of this fork and author of the changes documented in **Changes in this fork**.

### Original Android port authors

* **[Gregory Klushnikov](https://vk.com/grishka)** — idea and the original J2ME to Android port.
* **[Evgeny Zinoviev](https://vk.com/ez)** — porting/levels manager/levels API/graphics/everything else development, graphics.

### All GD Levels community collection compilers

- **[neon5916](https://4pda.to/forum/index.php?showtopic=579989&view=findpost&p=142393820)** — original large collection of community MRG packs, including material from GDmod.ru and the now-closed gdmods.alibom.net.
- **[Hollow Shell](https://4pda.to/forum/index.php?showtopic=579989&view=findpost&p=142398139)** — merged collections, removed duplicate files, renumbered and sorted the 3,299-pack archive `All_GD_Levels.zip` (330 folders), published on 4PDA on 12 March 2026.

These are credits for compiling and publishing the archive, not assertions of authorship of every individual track or a blanket license for redistribution. **dpsmpx** is the author of this unofficial Android modification and the archive adaptation. Original per-track authorship remains with the respective creators. Both source posts and the mod author's name are also included in the Russian and English in-game About screen.

### Codebrew GDTR Authors

* **Tors Björn Henrik Johansson** — system/game logic/interface, testing, levels design
* **Set Elis Norman** — graphics/physics/mathematics/system/tools programming, levels design
* **Per David Jacobsson** — physics programming, game graphics, levels design

For more information about the original game project, please visit [Codebrew Software](http://codebrew.se).

---

**Project status:** this repository is an unofficial, independently maintained fork of the original Android port. The distinction between the GPL-covered port code and the original game's third-party intellectual property is intentional and should be preserved in redistribution and documentation.