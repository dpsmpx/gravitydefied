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
import zipfile
import zlib
from mrg_source_audit import PIN, fetch, geometry

ROOT = pathlib.Path(__file__).resolve().parents[1]
CATALOG = ROOT / "app/src/main/assets/mrg-catalog-v1.tsv"
OUT = ROOT / ".mrg-bundle/assets/bundled-mrg"
CACHE = ROOT / ".mrg-bundle/cache"
SOURCES = {"WHEELIE": "Wheelie", "GDTR": "GDTR", "GDMOD": "GDmod"}
ORDER = {"WHEELIE": 0, "GDTR": 1, "GDMOD": 2}
HEX = re.compile(r"[0-9a-f]{64}")

def digest(data):
    return hashlib.sha256(data).hexdigest()

def read_catalog(path):
    raw = path.read_bytes()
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

def validate(data, geom, refs):
    sha = digest(data)
    for source, sid, size, expected, counts in refs:
        if len(data) == size and sha == expected:
            actual_counts, actual_geom = geometry(data)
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
    return f"https://gdmod.ru/?get=levels.mrg&id={sid}"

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

def marker(raw):
    return ("GD-MRG-BUNDLE-v1\t" + digest(raw) + "\n").encode("ascii")

def verify(raw, groups, out):
    if (out / "complete.tsv").read_bytes() != marker(raw):
        raise ValueError("Bundle marker does not match catalog")
    expected = {geom + ".mrg" for geom in groups} | {"complete.tsv"}
    if {p.name for p in out.iterdir()} != expected:
        raise ValueError("Bundle is incomplete or contains unexpected assets")
    raw_bytes = compressed = 0
    for geom, refs in groups.items():
        data = bounded_file(out / (geom + ".mrg"), refs)
        validate(data, geom, refs)
        raw_bytes += len(data)
        compressor = zlib.compressobj(9, zlib.DEFLATED, -15)
        compressed += len(compressor.compress(data) + compressor.flush())
    print(f"Verified {len(groups)} packs, {raw_bytes} MRG bytes, {compressed} raw DEFLATE bytes (before APK overhead)")
    return raw_bytes

def build(raw, groups, out, cache, mirror_dir=None):
    out.mkdir(parents=True, exist_ok=True)
    cache.mkdir(parents=True, exist_ok=True)
    (out / "complete.tsv").unlink(missing_ok=True)
    for i, (geom, refs) in enumerate(groups.items(), 1):
        data = obtain(geom, refs, cache, mirror_dir=mirror_dir)
        target = out / (geom + ".mrg")
        target.write_bytes(data)
        if i % 50 == 0 or i == len(groups):
            print(f"Bundled {i}/{len(groups)}", flush=True)
    # Reject unexpected files rather than silently packaging obsolete content.
    if {p.name for p in out.iterdir()} != {g + ".mrg" for g in groups}:
        raise ValueError("Unexpected asset; remove stale output directory and retry")
    (out / "complete.tsv").write_bytes(marker(raw))
    try:
        verify(raw, groups, out)
    except Exception:
        (out / "complete.tsv").unlink(missing_ok=True)
        raise

def inspect_apk(apk, groups, raw):
    with zipfile.ZipFile(apk) as archive:
        prefix = "assets/bundled-mrg/"
        infos = [i for i in archive.infolist() if i.filename.startswith(prefix)]
        expected = {prefix + g + ".mrg" for g in groups} | {prefix + "complete.tsv"}
        if len(infos) != len(expected) or {i.filename for i in infos} != expected:
            raise ValueError("APK is missing assets or has duplicate/unexpected entries")
        if archive.read(prefix + "complete.tsv") != marker(raw):
            raise ValueError("APK marker mismatch")
        if archive.read("assets/mrg-catalog-v1.tsv") != raw:
            raise ValueError("APK catalog mismatch")
        for geom, refs in groups.items():
            name = prefix + geom + ".mrg"
            if archive.getinfo(name).file_size not in {r[2] for r in refs}:
                raise ValueError("APK entry size mismatch")
            validate(archive.read(name), geom, refs)
        mrg = [i for i in infos if i.filename.endswith(".mrg")]
        raw_size = sum(i.file_size for i in mrg)
        compressed_size = sum(i.compress_size for i in mrg)
        stored = sum(i.compress_type == zipfile.ZIP_STORED for i in mrg)
        if compressed_size > raw_size:
            raise ValueError("Unexpected MRG compression expansion")
        print(f"APK {apk.stat().st_size} bytes; {len(mrg)} unique MRGs, {raw_size} raw MRG bytes, {compressed_size} ZIP payload bytes, {stored} stored entries")
        return {"apk_bytes": apk.stat().st_size, "unique_packs": len(mrg),
                "mrg_raw_bytes": raw_size, "mrg_compressed_bytes": compressed_size,
                "stored_entries": stored, "catalog_sha256": digest(raw)}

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
    if args.apk:
        report = inspect_apk(args.apk, groups, raw)
        if args.report:
            args.report.parent.mkdir(parents=True, exist_ok=True)
            args.report.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    elif args.verify_only:
        verify(raw, groups, OUT)
    elif args.acknowledge_rights:
        build(raw, groups, OUT, CACHE, args.mirror_dir)
    else:
        parser.error("Use --acknowledge-rights only after checking authorization for the intended use.")

if __name__ == "__main__":
    main()
