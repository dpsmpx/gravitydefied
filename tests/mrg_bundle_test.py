#!/usr/bin/env python3
"""Offline synthetic fixtures exercise the bundle builder without downloading community data."""
import pathlib
import struct
import tempfile
import sys
import zipfile
sys.path.insert(0,str(pathlib.Path(__file__).resolve().parents[1]/"tools"))
import bundle_mrg_packs as bundle

def pack(y):
    record=struct.pack(">BiiiiHiiBb",51,0,15*8192,8192,y*8192,2,0,0,1,y)
    header=b"".join(struct.pack(">ii",1,34+i*len(record))+bytes([65+i,0]) for i in range(3))+struct.pack(">i",0)
    return header+record*3

with tempfile.TemporaryDirectory() as tmp:
    root=pathlib.Path(tmp)
    a,b=pack(0),pack(1)
    parts=root/"parts";parts.mkdir()
    target=root/"reconstructed"/"archive.zip"
    payload=b"PK"+bytes(range(256))*2
    sizes=(200,200,len(payload)-400)
    offset=0
    for i,size in enumerate(sizes):
        (parts/f"part-{i:02d}.bin").write_bytes(payload[offset:offset+size])
        offset+=size
    assert bundle.assemble_archive(parts,target,sizes,bundle.digest(payload))==target
    assert target.read_bytes()==payload
    # Same-sized corruption must fail and must not overwrite previously verified ZIP.
    p=parts/"part-01.bin"
    correct=p.read_bytes()
    p.write_bytes(bytes([correct[0]^1])+correct[1:])
    try:bundle.assemble_archive(parts,target,sizes,bundle.digest(payload))
    except ValueError as e:assert "checksum mismatch" in str(e)
    else:raise AssertionError("Corrupt part accepted")
    assert target.read_bytes()==payload
    p.unlink()
    try:bundle.assemble_archive(parts,target,sizes,bundle.digest(payload))
    except ValueError as e:assert "Missing or unexpected" in str(e)
    else:raise AssertionError("Missing part accepted")
    p.write_bytes(correct)
    (parts/"extra.bin").write_bytes(b"x")
    try:bundle.assemble_archive(parts,target,sizes,bundle.digest(payload))
    except ValueError as e:assert "Missing or unexpected" in str(e)
    else:raise AssertionError("Unexpected part accepted")
    (parts/"extra.bin").unlink()
    p.write_bytes(correct[:-1])
    try:bundle.assemble_archive(parts,target,sizes,bundle.digest(payload))
    except ValueError as e:assert "part size" in str(e)
    else:raise AssertionError("Truncated part accepted")
    assert target.read_bytes()==payload
    ga,gb=bundle.geometry(a)[1],bundle.geometry(b)[1]
    def row(source,sid,data,geom):
        return "\t".join(map(str,[source,sid,len(data),bundle.digest(data),geom,1,1,1,0,"Name","Author"]))
    index=root/"index.tsv"
    index.write_text("# GD-MRG-CATALOG-v1\n"+row("GDTR",1,a,ga)+"\n"+row("WHEELIE",1,a,ga)+"\n"+row("GDMOD",2,b,gb)+"\n",encoding="utf-8")
    raw,groups=bundle.read_catalog(index)
    assert len(groups)==2 and groups[ga][0][0]=="WHEELIE"
    fingerprints=[]
    assert bundle.geometry(a,fingerprints)[1]==ga and len(fingerprints)==3 and len(set(fingerprints))==1
    # Archive duplicates cannot be added even under a different pack/source identity.
    archive_refs=[("ARCHIVE",1,len(b),bundle.digest(b),(1,1,1,0))]
    bundle.DEFAULT_SHA256=bundle.digest(a)
    novelty=bundle.Novelty({ga:groups[ga],gb:archive_refs},a)
    novelty.accept(a,ga,groups[ga])
    try:novelty.accept(b,gb,archive_refs)
    except ValueError as e:assert "Duplicate new track geometry" in str(e)
    else:raise AssertionError("Internal duplicate in archive pack accepted")
    overlap_refs=[("ARCHIVE",2,len(a),bundle.digest(a),(1,1,1,0))]
    novelty=bundle.Novelty({ga:overlap_refs},a)
    try:novelty.accept(a,ga,overlap_refs)
    except ValueError as e:assert "Duplicate new track geometry" in str(e)
    else:raise AssertionError("Existing geometry duplicated")
    cache=root/"cache";cache.mkdir()
    out=root/"assets";out.mkdir()
    calls=[]
    def download(source,url,limit,verbose):
        calls.append(source)
        return a if source=="Wheelie" else b,[]
    assert bundle.obtain(ga,groups[ga],cache,download,lambda _:None)==a
    assert bundle.obtain(ga,groups[ga],cache,download,lambda _:None)==a and calls==["Wheelie"]
    # Pinned mirror checkout can serve hundreds of verified files in one fetch.
    (cache/(ga+".mrg")).unlink()
    mirror=root/"mirror";mirror.mkdir()
    (mirror/"1.mrg").write_bytes(a)
    assert bundle.obtain(ga,groups[ga],cache,download,lambda _:None,mirror)==a
    assert calls==["Wheelie"]
    (cache/(ga+".mrg")).unlink()
    (mirror/"1.mrg").write_bytes(b)
    assert bundle.obtain(ga,groups[ga],cache,download,lambda _:None,mirror)==a
    assert calls==["Wheelie","Wheelie"]
    for geom,data in ((ga,a),(gb,b)):
        (out/(geom+".mrg")).write_bytes(data)
    (out/"complete.tsv").write_bytes(bundle.marker(raw))
    assert bundle.verify(raw,groups,out)==len(a)+len(b)
    apk=root/"app.apk"
    with zipfile.ZipFile(apk,"w",compression=zipfile.ZIP_DEFLATED) as z:
        z.writestr("assets/mrg-catalog-v1.tsv",raw)
        for file in out.iterdir():z.write(file,"assets/bundled-mrg/"+file.name)
    report=bundle.inspect_apk(apk,groups,raw)
    assert report["unique_packs"]==2 and report["mrg_raw_bytes"]==len(a)+len(b)
    assert report["mrg_compressed_bytes"]<=report["mrg_raw_bytes"]
    (out/(gb+".mrg")).write_bytes(a)
    try:bundle.verify(raw,groups,out)
    except ValueError:pass
    else:raise AssertionError("Corruption accepted")
    (out/(gb+".mrg")).unlink()
    try:bundle.verify(raw,groups,out)
    except ValueError:pass
    else:raise AssertionError("Partial bundle accepted")
print("Offline MRG bundle tests PASS")
