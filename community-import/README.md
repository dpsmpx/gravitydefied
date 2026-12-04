# All GD Levels archive expansion

Status: audited archive committed as 16 binary parts; full APK CI pending.

The exact audited **All_GD_Levels_new_packs.zip** is stored in `parts/part-00.bin` through `parts/part-15.bin` (15 × 1,500,000 bytes + 440,643 bytes). The builder reconstructs it in `.mrg-bundle/import/` and verifies the complete size and SHA-256 before parsing. No external download or manual upload is needed. Its exact byte length is 22,940,643; SHA-256:

`83428c4c4ebf76d20d9471e253eca47111ce010d2f1fb9c65d6b096b5872f146`

## Provenance and audit

- Input: maintainer-supplied All_GD_Levels.zip, SHA-256 `b62553a9d9ae280f3237f682b1d97ce019c7addea931f0e2689d75da0ebcc2e0`. The original publication and collection compilers were subsequently identified from the 4PDA discussion (see below). The ZIP preserves original filenames, names as raw hex, difficulty groups, source indices, and aliases. Individual track author fields remain unknown; the compilation credits do not replace them.
- 3,299 MRGs; 3,296 readable headers after bounded recovery. 241,102 identified track entries, 234,068 structurally valid entries, 7,034 rejected entries plus 3 unreadable headers. 303 records recovered across invalid pointers, never across independently valid records. Long names retained in provenance; output names obey the game's 39-byte limit. Legacy non-increasing X points discarded exactly as by the original reader.
- 107,347 unique canonical geometries. Compared to the exact signed 1.2.0 APK (SHA-256 `be3dcfc2e6af5c10cff7bdbd0ebf6e4ec880320072e2497a926833c88e71c741`): 38,168 existing unique tracks including default, 38,110 overlap. Seven more records fail the Loader start-marker preflight and are quarantined. No fabricated coordinates/markers. 1,152 included records have marker-range warnings; structural recognition is not proof of playability.
- 69,230 additions: easy 25,968, medium 20,553, hard 22,709. 1,754 source-file packs remain separate, 56 merged directory packs and one residual merged pack preserve difficulty assignments without repeating tracks to fill empty mandatory groups.
- New MRG bytes: 14,101,120; ZIP compressed MRG payload 10,020,759 bytes. Combined catalog target 2,661 packs (plus original default), 107,398 unique track geometries. Historical duplicate references in the original 850 packs are retained unchanged, to preserve pack IDs/progress. All new entries are unique relative to every original and new entry.
- Local Java validation used the exact Git blobs of MrgValidator.java (`f7163685cbfc8f23efc3ef886d1e314ee9b9633a`) and LevelHeader.java (`99f36968164fc0fcd1429483f8817ef1eb3bb73f`): all 851 original/default packs and 1,811 added packs passed validation, canonical pack identity and per-track uniqueness checks. Actual gameplay Loader selection test for each new track is required in CI.

## Original collection credits

- **[neon5916](https://4pda.to/forum/index.php?showtopic=579989&view=findpost&p=142393820)** — original large collection of community MRG packs, including material from GDmod.ru and the now-closed gdmods.alibom.net.
- **[Hollow Shell](https://4pda.to/forum/index.php?showtopic=579989&view=findpost&p=142398139)** — merged collections, removed duplicate files, renumbered and sorted the 3,299-pack archive `All_GD_Levels.zip` (330 folders), published on 4PDA on 12 March 2026.

These are credits for compiling and publishing the archive, not assertions of authorship of every individual track or a blanket license for redistribution. **dpsmpx** is the author of this unofficial Android modification and the archive adaptation. Original per-track authorship remains with the respective creators. Both source posts and the mod author's name are also included in the Russian and English in-game About screen.

## Bundle

For manual inspection, concatenate the binary parts in numeric order (e.g. `cat community-import/parts/part-*.bin > All_GD_Levels_new_packs.zip` in a POSIX shell) and verify the checksum above. The ZIP includes catalog.tsv, canonical MRGs under packs/, audit.json, membership.tsv, aliases.tsv, source-tracks.tsv, rejected.tsv and loader-rejected.tsv. The builder reads only catalog and MRG payloads into the generated APK, preserving the old catalog unchanged for online fallback. The generated expanded catalog is marker-bound and exposed only with a complete verified offline bundle. CI fails on missing/altered assets, duplicate new tracks, changed base identity, or a rejected Loader selection.

Original individual track authors and redistribution permissions have not been independently established; the source archive and attribution do not grant blanket licensing. Preserve all known credit and confirm redistribution authorization before publishing.
