#!/usr/bin/env python3
"""Materialize the pinned, deduplicated catalog for an explicitly authorized offline APK.

Normal CI and builds never fetch community content. Cache files are revalidated
against the catalog; the completion marker is written only after every pack passes.
"""
import argparse
import collections
import hashlib
import json
import pathlib
import re
import time
import tempfile
import zipfile
import zlib
from mrg_source_audit import PIN, fetch, geometry

ROOT = pathlib.Path(__file__).resolve().parents[1]
CATALOG = ROOT / "app/src/main/assets/mrg-catalog-v1.tsv"
OUT = ROOT / ".mrg-bundle/assets/bundled-mrg"
CACHE = ROOT / ".mrg-bundle/cache"
ARCHIVE = ROOT / ".mrg-bundle/import/All_GD_Levels_new_packs.zip"
ARCHIVE_PARTS = ROOT / "community-import/parts"
ARCHIVE_PART_SIZES = (1500000,) * 15 + (440643,)
ARCHIVE_SIZE = sum(ARCHIVE_PART_SIZES)
ARCHIVE_SHA256 = "83428c4c4ebf76d20d9471e253eca47111ce010d2f1fb9c65d6b096b5872f146"
BASE_CATALOG_SHA256 = "05f505fafc49fe5410810f7197536096f912376b261ae0f118f1507b7dcbb3ad"
DEFAULT_SHA256 = "57c1fe3b295f7b63a915c6eea1a50ba0d0db2d5b5e3ac1767ac08ee48ff94ffe"
DEFAULT_MRG = ROOT / "app/src/main/assets/levels.mrg"
EXPANDED = "mrg-catalog-expanded-v1.tsv"
SOURCES = {"WHEELIE": "Wheelie", "GDTR": "GDTR", "GDMOD": "GDmod", "ARCHIVE": "Local archive"}
ORDER = {"WHEELIE": 0, "GDTR": 1, "GDMOD": 2, "ARCHIVE": 3}
HEX = re.compile(r"[0-9a-f]{64}")

def digest(data):
    return hashlib.sha256(data).hexdigest()

def assemble_archive(parts_dir, target, sizes, expected_sha):
    """Reassemble the exact audited ZIP from committed binary parts; fail closed."""
    names = [f"part-{i:02d}.bin" for i in range(len(sizes))]
    if not parts_dir.is_dir() or {p.name for p in parts_dir.iterdir()} != set(names):
        raise ValueError("Missing or unexpected archive parts")
    target.parent.mkdir(parents=True, exist_ok=True)
    sha = hashlib.sha256()
    temp = None
    try:
        with tempfile.NamedTemporaryFile(dir=target.parent, prefix=".archive-", delete=False) as out:
            temp = pathlib.Path(out.name)
            for name, size in zip(names, sizes):
                path = parts_dir / name
                if not path.is_file() or path.stat().st_size != size:
                    raise ValueError("Incorrect archive part size: " + name)
                with path.open("rb") as src:
                    data = src.read(size + 1)
                if len(data) != size:
                    raise ValueError("Archive part changed: " + name)
                sha.update(data)
                out.write(data)
        if sha.hexdigest() != expected_sha or temp.stat().st_size != sum(sizes):
            raise ValueError("Reassembled archive checksum mismatch")
        temp.replace(target)
        print(f"Verified reassembled archive: {sum(sizes)} bytes, SHA-256 {expected_sha}")
        return target
    finally:
        if temp is not None:
            temp.unlink(missing_ok=True)

def read_catalog(path):
    return parse_catalog(path.read_bytes())

def parse_catalog(raw):
    lines = raw.decode("utf-8").splitlines()
    if not lines or lines[0] != "# GD-MRG-CATALOG-v1":
        raise ValueError("Invalid catalog")
    groups = collections.defaultdict(list)
    seen = set()
    for line in lines[1:]:
        if not line:
            continue
        row = line.split("\t")
        if len(row) != 11:
            raise ValueError("Invalid catalog row")
        source, sid, size, sha, geom = row[:5]
        counts = tuple(map(int, row[5:9]))
        sid, size = int(sid), int(size)
        if (source not in SOURCES or sid <= 0 or not 0 < size <= 16*1024*1024
                or not HEX.fullmatch(sha) or not HEX.fullmatch(geom)
                or (source, sid) in seen or any(not 0 <= n <= 16384 for n in counts)
                or min(counts[:3]) == 0):
            raise ValueError("Invalid catalog entry")
        seen.add((source, sid))
        if groups[geom] and groups[geom][0][4] != counts:
            raise ValueError("Conflicting geometry counts")
        groups[geom].append((source, sid, size, sha, counts))
    if not groups:
        raise ValueError("Empty catalog")
    for refs in groups.values():
        refs.sort(key=lambda r: (ORDER[r[0]], r[1]))
    return raw, dict(sorted(groups.items()))

def validate(data, geom, refs, track_hashes=None):
    sha = digest(data)
    for source, sid, size, expected, counts in refs:
        if len(data) == size and sha == expected:
            actual_counts, actual_geom = geometry(data, track_hashes)
            if actual_geom != geom or tuple(actual_counts) != counts:
                raise ValueError("Geometry or counts changed")
            return
    raise ValueError("Catalog size/checksum mismatch")

def address(ref):
    source, sid = ref[:2]
    if source == "WHEELIE":
        return f"https://raw.githubusercontent.com/MihailPreis/Wheelie/{PIN}/mods-src/packs/{sid}.mrg"
    if source == "GDTR":
        return f"https://static.gdtr.net/tracks/{sid}.mrg"
    if source == "GDMOD":
        return f"https://gdmod.ru/?get=levels.mrg&id={sid}"
    raise ValueError("Archive packs have no network source")

def bounded_file(path, refs):
    if path.stat().st_size not in {r[2] for r in refs}:
        raise ValueError("Unexpected local file size")
    return path.read_bytes()

def obtain(geom, refs, cache, download=fetch, pause=time.sleep, mirror_dir=None):
    target = cache / (geom + ".mrg")
    if target.is_file():
        try:
            data = bounded_file(target, refs)
            validate(data, geom, refs)
            return data
        except (ValueError, OSError):
            target.unlink()
    errors = []
    for ref in refs:
        if mirror_dir is not None and ref[0] == "WHEELIE":
            try:
                data = bounded_file(mirror_dir / (str(ref[1]) + ".mrg"), [ref])
                validate(data, geom, [ref])
                temp = target.with_suffix(".tmp")
                temp.write_bytes(data)
                temp.replace(target)
                return data
            except (ValueError, OSError) as exc:
                errors.append(f"local Wheelie:{ref[1]}: {exc}")
        try:
            data, _ = download(SOURCES[ref[0]], address(ref), ref[2], verbose=False)
            validate(data, geom, [ref])
            temp = target.with_suffix(".tmp")
            temp.write_bytes(data)
            temp.replace(target)
            return data
        except Exception as exc:
            errors.append(f"{ref[0]}:{ref[1]}: {exc}")
        finally:
            pause(.45)
    raise ValueError(f"{geom}: " + "; ".join(errors))

def is_archive(refs):
    return all(r[0] == "ARCHIVE" for r in refs)

def expanded_catalog(base_raw, path):
    # The binary collection was independently validated against the signed v1.2.0 APK.
    if not path.is_file():
        raise ValueError("Missing reassembled pinned archive")
    if path.stat().st_size != ARCHIVE_SIZE or digest(path.read_bytes()) != ARCHIVE_SHA256:
        raise ValueError("Archive import SHA-256 mismatch")
    if digest(base_raw) != BASE_CATALOG_SHA256:
        raise ValueError("Base catalog changed: re-audit archive overlap before packaging")
    with zipfile.ZipFile(path) as z:
        if len(z.namelist()) != len(set(z.namelist())):
            raise ValueError("Duplicate archive ZIP entry")
        info = z.getinfo("catalog.tsv")
        if info.file_size > 1024*1024:
            raise ValueError("Oversized archive catalog")
        new_raw, new_groups = parse_catalog(z.read(info))
        if (len(new_groups) != 1811 or any(len(r) != 1 or not is_archive(r) for r in new_groups.values())
                or sum(sum(r[0][4]) for r in new_groups.values()) != 69230):
            raise ValueError("Unexpected archive catalog counts")
        expected = {"packs/"+g+".mrg" for g in new_groups}
        if {n for n in z.namelist() if n.startswith("packs/")} != expected:
            raise ValueError("Archive MRG file set mismatch")
    raw, groups = parse_catalog(base_raw.rstrip(b"\n") + b"\n" + new_raw.split(b"\n", 1)[1])
    if len(groups) != 2661 or any(any(r[0] == "ARCHIVE" for r in refs) and not is_archive(refs) for refs in groups.values()):
        raise ValueError("Unexpected overlap of archive and base packs")
    return raw, groups

class Novelty:
    """Track-level checks for new data, retaining existing pack identities and scores."""
    def __init__(self, groups, default_data):
        self.enabled = any(is_archive(r) for r in groups.values())
        self.old = set()
        self.new = set()
        if self.enabled:
            if default_data is None or digest(default_data) != DEFAULT_SHA256:
                raise ValueError("Default MRG changed: re-audit archive overlap")
            hashes = []
            geometry(default_data, hashes)
            self.old.update(hashes)
    def accept(self, data, geom, refs):
        hashes = [] if self.enabled else None
        validate(data, geom, refs, hashes)
        if self.enabled:
            if is_archive(refs):
                for h in hashes:
                    if h in self.old or h in self.new:
                        raise ValueError("Duplicate new track geometry: " + h)
                    self.new.add(h)
            else:
                self.old.update(hashes)
    def finish(self):
        if not self.enabled:
            return {}
        if len(self.old) != 38168 or len(self.new) != 69230:
            raise ValueError("Archive track totals do not match audited collection")
        print(f"Verified track-level novelty: {len(self.old)} existing, {len(self.new)} additions, {len(self.old)+len(self.new)} unique total")
        return {"existing_unique_tracks":len(self.old),"new_unique_tracks":len(self.new),
                "total_unique_tracks":len(self.old)+len(self.new)}

def ordered_groups(groups):
    # Old geometries must be inspected before any novelty check on the additions.
    return sorted(groups.items(), key=lambda item: (is_archive(item[1]), item[0]))

def marker(raw):
    return ("GD-MRG-BUNDLE-v1\t" + digest(raw) + "\n").encode("ascii")

def verify(raw, groups, out, default_data=None):
    if (out / "complete.tsv").read_bytes() != marker(raw):
        raise ValueError("Bundle marker does not match catalog")
    expected = {geom + ".mrg" for geom in groups} | {"complete.tsv"}
    if {p.name for p in out.iterdir()} != expected:
        raise ValueError("Bundle is incomplete or contains unexpected assets")
    raw_bytes = compressed = 0
    novelty = Novelty(groups, default_data)
    for geom, refs in ordered_groups(groups):
        data = bounded_file(out / (geom + ".mrg"), refs)
        novelty.accept(data, geom, refs)
        raw_bytes += len(data)
        compressor = zlib.compressobj(9, zlib.DEFLATED, -15)
        compressed += len(compressor.compress(data) + compressor.flush())
    novelty.finish()
    print(f"Verified {len(groups)} packs, {raw_bytes} MRG bytes, {compressed} raw DEFLATE bytes (before APK overhead)")
    return raw_bytes

def build(raw, groups, out, cache, mirror_dir=None, archive_path=None):
    base_groups = groups
    if archive_path is not None:
        raw, groups = expanded_catalog(raw, archive_path)
    out.mkdir(parents=True, exist_ok=True)
    cache.mkdir(parents=True, exist_ok=True)
    (out / "complete.tsv").unlink(missing_ok=True)
    (out.parent / EXPANDED).unlink(missing_ok=True)
    for i, (geom, refs) in enumerate(base_groups.items(), 1):
        data = obtain(geom, refs, cache, mirror_dir=mirror_dir)
        target = out / (geom + ".mrg")
        target.write_bytes(data)
        if i % 50 == 0 or i == len(base_groups):
            print(f"Bundled base {i}/{len(base_groups)}", flush=True)
    if archive_path is not None:
        with zipfile.ZipFile(archive_path) as z:
            for geom, refs in groups.items():
                if not is_archive(refs):
                    continue
                info = z.getinfo("packs/"+geom+".mrg")
                if info.file_size != refs[0][2]:
                    raise ValueError("Unexpected archive MRG size")
                data = z.read(info)
                validate(data, geom, refs)
                (out/(geom+".mrg")).write_bytes(data)
        (out.parent / EXPANDED).write_bytes(raw)
    # Reject unexpected files rather than silently packaging obsolete content.
    if {p.name for p in out.iterdir()} != {g + ".mrg" for g in groups}:
        raise ValueError("Unexpected asset; remove stale output directory and retry")
    (out / "complete.tsv").write_bytes(marker(raw))
    try:
        verify(raw, groups, out, DEFAULT_MRG.read_bytes() if archive_path is not None else None)
    except Exception:
        (out / "complete.tsv").unlink(missing_ok=True)
        (out.parent / EXPANDED).unlink(missing_ok=True)
        raise

def inspect_apk(apk, groups, raw, base_raw=None):
    with zipfile.ZipFile(apk) as archive:
        prefix = "assets/bundled-mrg/"
        infos = [i for i in archive.infolist() if i.filename.startswith(prefix)]
        expected = {prefix + g + ".mrg" for g in groups} | {prefix + "complete.tsv"}
        if len(infos) != len(expected) or {i.filename for i in infos} != expected:
            raise ValueError("APK is missing assets or has duplicate/unexpected entries")
        if archive.read(prefix + "complete.tsv") != marker(raw):
            raise ValueError("APK marker mismatch")
        if archive.read("assets/mrg-catalog-v1.tsv") != (base_raw if base_raw is not None else raw):
            raise ValueError("APK base catalog mismatch")
        if base_raw is not None and archive.read("assets/"+EXPANDED) != raw:
            raise ValueError("APK expanded catalog mismatch")
        novelty = Novelty(groups, archive.read("assets/levels.mrg") if base_raw is not None else None)
        for geom, refs in ordered_groups(groups):
            name = prefix + geom + ".mrg"
            if archive.getinfo(name).file_size not in {r[2] for r in refs}:
                raise ValueError("APK entry size mismatch")
            novelty.accept(archive.read(name), geom, refs)
        track_report = novelty.finish()
        mrg = [i for i in infos if i.filename.endswith(".mrg")]
        raw_size = sum(i.file_size for i in mrg)
        compressed_size = sum(i.compress_size for i in mrg)
        stored = sum(i.compress_type == zipfile.ZIP_STORED for i in mrg)
        if compressed_size > raw_size:
            raise ValueError("Unexpected MRG compression expansion")
        print(f"APK {apk.stat().st_size} bytes; {len(mrg)} unique MRGs, {raw_size} raw MRG bytes, {compressed_size} ZIP payload bytes, {stored} stored entries")
        return {"apk_bytes": apk.stat().st_size, "unique_packs": len(mrg),
                "mrg_raw_bytes": raw_size, "mrg_compressed_bytes": compressed_size,
                "stored_entries": stored, "catalog_sha256": digest(raw), **track_report}

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--acknowledge-rights", action="store_true", help="Confirm authorization for the intended use of community data")
    parser.add_argument("--verify-only", action="store_true", help="Offline check, never download")
    parser.add_argument("--apk", type=pathlib.Path, help="Verify actual APK contents and compression")
    parser.add_argument("--mirror-dir", type=pathlib.Path, help="Optional pinned Wheelie packs directory; all bytes are still checked against the catalog")
    parser.add_argument("--report", type=pathlib.Path, help="Write verified APK size report (requires --apk)")
    args = parser.parse_args()
    raw, groups = read_catalog(CATALOG)
    if args.report and not args.apk:
        parser.error("--report requires --apk")
    if args.apk or args.verify_only or args.acknowledge_rights:
        assemble_archive(ARCHIVE_PARTS, ARCHIVE, ARCHIVE_PART_SIZES, ARCHIVE_SHA256)
    if args.apk:
        expanded, full_groups = expanded_catalog(raw, ARCHIVE)
        report = inspect_apk(args.apk, full_groups, expanded, raw)
        if args.report:
            args.report.parent.mkdir(parents=True, exist_ok=True)
            args.report.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    elif args.verify_only:
        expanded, full_groups = expanded_catalog(raw, ARCHIVE)
        if (OUT.parent / EXPANDED).read_bytes() != expanded:
            raise ValueError("Generated expanded catalog mismatch")
        verify(expanded, full_groups, OUT, DEFAULT_MRG.read_bytes())
    elif args.acknowledge_rights:
        build(raw, groups, OUT, CACHE, args.mirror_dir, ARCHIVE)
    else:
        parser.error("Use --acknowledge-rights only after checking authorization for the intended use.")

if __name__ == "__main__":
    main()
