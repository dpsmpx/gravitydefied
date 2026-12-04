# Community mod packs and offline edition

## Catalog snapshot

The checked-in [verified catalog](app/src/main/assets/mrg-catalog-v1.tsv) records 2,426 successfully validated source entries grouped into 850 unique geometry identities, with 44,410 track entries across those packs and 8,907,480 bytes of unique MRG payload. See [source audit report](tools/mrg-catalog-report.json). These are snapshot counts, not a claim that every file on the external sites is valid or unchanged today.

| Source | Verified entries | Attribution |
| --- | ---: | --- |
| [GDTR.net Mods](https://gdtr.net/levels/) | 793 | Original community catalog, credited pack authors |
| [Wheelie!](https://github.com/MihailPreis/Wheelie) | 793 | MihailPreis web port; GDTR community mirror at commit `a11ab72e4e83fcd97031145a4bcb4a8985af9e24` |
| [GDmod.ru](https://gdmod.ru/tracks/) | 840 | Community-created level packs and online editor |

Source IDs, names, original author labels, byte sizes, binary SHA-256 and canonical geometry hashes remain in the TSV; aliases are retained for attribution and search. A single binary is selected per geometry, preferring the pinned Wheelie mirror, then GDTR, then GDmod. No altered geometry is substituted if sources change.

## Rights and attribution

This unofficial fork credits Codebrew Software, the original Android port authors Gregory Klushnikov and Evgeny Zinoviev, MihailPreis for the Wheelie mirror, GDTR and GDmod communities, and each individual pack author as recorded in the catalog. See [README](README.md#licensing-attribution-and-third-party-rights) and [GPL-2.0 license](LICENSE.txt).

Wheelie's repository declares GPL-2.0 and identifies its MRG collection as a mirror of GDTR community packs. GDTR and GDmod make individual packs available for download and identify their authors. A blanket license authorizing redistribution of **all individual packs** has not been established. The GPL notice for software does not relicense third-party level data, trademarks, or assets. Author credits are not a substitute for permission.

For a full offline distribution, verify the applicable permissions and license notices with the relevant rights holders. Preserve any additional per-pack conditions. The source repository contains metadata only; generated MRG files are ignored by Git. Maintainer CI and manually triggered signed builds produce full offline APK artifacts at the maintainer's request. These artifacts are not GitHub Releases, but access is governed by repository permissions; they are not necessarily private. This is a technical capability for authorized use, not a claim of legal clearance.

## Reproducible offline APK

Requirements: Python 3.9+ (standard library), Java 17, Android SDK 36, project-compatible Gradle. From the repository root, after confirming authorization for the intended use:

```sh
python3 tools/bundle_mrg_packs.py --acknowledge-rights
gradle --no-daemon -PbundledMods=true :app:assembleDebug
python3 tools/bundle_mrg_packs.py --apk app/build/outputs/apk/debug/app-debug.apk
```

The first command downloads only one verified file per geometry (tries alternative source aliases if necessary), reuses a checksum-verified local cache, and fails rather than marking an incomplete collection complete. HTTPS-only bounded fetching uses the existing source audit transport. The generated marker binds the bundle to the exact catalog bytes. The Gradle opt-in verifies the entire asset set before building; ordinary local Gradle builds never download community assets. Maintainer CI enables this flag automatically, uses a cache keyed by the exact catalog, and on a cache miss checks out the pinned Wheelie mirror once (760 of the 850 geometries can be obtained from it). Remaining packs use the verified HTTPS source aliases. External PR builds remain metadata-only. The one-time final signed release is gated by successful master Android CI; after tag v1.2.0 exists, automatic signing is skipped. The APK verification command verifies all included assets, checks the marker and catalog, and reports actual APK size and compressed ZIP payload. For a refreshed catalog, remove stale generated output under `.mrg-bundle/assets/bundled-mrg/` and rerun; the cache may be retained and is revalidated.

Each MRG is packaged as a separate asset, allowing Android's APK ZIP compression and independent decompression. No nested compressed archive, mass startup extraction, or RAM preload. Only selected packs are copied into the existing writable installed-pack storage (to retain edits and progress); unselected packs stay in the APK. Already installed identical packs are reused. The built-in library uses the same source credits and does not invoke network transfer for a selected offline pack.

The verified catalog's raw payload is about 8.91 MB; actual compression and overhead are measured by the APK verification command, not inferred from raw size. The actual measurements are emitted as `mod-bundle-size.json` in successful full-build CI artifacts. A build fails if any of the 850 expected geometries is absent, invalid or duplicated. The maintainer requested the final signed v1.2.0 distribution. The original source and attribution notices remain applicable; no blanket redistribution license has been independently established.

## First verified full APK

[CI run 47279098634](https://github.com/dpsmpx/gravitydefied/actions/runs/47279098634), 2026-12-04: 850 unique MRGs, 8,907,480 raw bytes, 6,327,027 compressed ZIP payload bytes (29.0% reduction), 8,493,779-byte debug APK. All MRGs compressed; exact asset set, binary checksums and geometry checks passed. Device testing remains outstanding.

The offline selection path performs one fresh, serialized duplicate scan before extracting the selected asset. Different group counts are rejected using current file headers, not database metadata; matching counts require full canonical geometry comparison. Cancellation is checked between files, and a canceled selection does not automatically navigate even if installation has just committed.

## Additional maintainer-supplied archive (1.3.0)

The staged archive expansion is documented in [community-import/README.md](community-import/README.md). The original 850 packs retain their exact catalog and geometry identities; the generated expanded offline catalog adds 1,811 local-only packs and 69,230 previously absent track geometries. The default 31-track pack was included in deduplication. No archive-source network URL exists. Full builds reconstruct the exact verified ZIP from 16 committed binary parts (size and SHA-256 pinned in the builder), and APK validation independently recomputes per-track fingerprints and rejects any newly introduced duplicate. The metadata-only base build does not expose local archive entries. The original alias/rejection tables remain in the source ZIP, not the APK. Existing historical duplicate references are preserved for progress compatibility.

### All GD Levels attribution

- **[neon5916](https://4pda.to/forum/index.php?showtopic=579989&view=findpost&p=142393820)** — original large collection of community MRG packs, including material from GDmod.ru and the now-closed gdmods.alibom.net.
- **[Hollow Shell](https://4pda.to/forum/index.php?showtopic=579989&view=findpost&p=142398139)** — merged collections, removed duplicate files, renumbered and sorted the 3,299-pack archive `All_GD_Levels.zip` (330 folders), published on 4PDA on 12 March 2026.

These are credits for compiling and publishing the archive, not assertions of authorship of every individual track or a blanket license for redistribution. **dpsmpx** is the author of this unofficial Android modification and the archive adaptation. Original per-track authorship remains with the respective creators. Both source posts and the mod author's name are also included in the Russian and English in-game About screen.
