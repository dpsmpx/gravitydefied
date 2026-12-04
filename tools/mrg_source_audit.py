#!/usr/bin/env python3
"""Read-only network probes. No catalog index is published by this workflow."""
import hashlib
import json
import urllib.request
import urllib.error
import urllib.parse
import ssl
import struct
import time

PIN = "a11ab72e4e83fcd97031145a4bcb4a8985af9e24"
MAX_BYTES = 16 * 1024 * 1024
SAMPLES = {
    "GDTR": ["https://gdtr.net/mrg/1.mrg", "https://gdtr.net/mrg/2.mrg", "https://gdtr.net/mrg/78.mrg"],
    "Wheelie": [f"https://raw.githubusercontent.com/MihailPreis/Wheelie/{PIN}/mods-src/packs/{i}.mrg" for i in (1, 2, 78)],
    "GDmod": [f"https://gdmod.ru/?get=levels.mrg&id={i}" for i in (1153,1152,1151)]
}
HOSTS = {"GDTR": {"gdtr.net", "www.gdtr.net", "static.gdtr.net"}, "Wheelie": {"raw.githubusercontent.com"}, "GDmod": {"gdmod.ru", "www.gdmod.ru"}}
class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None

def fetch(source, url, max_bytes=MAX_BYTES, allow_html=False, verbose=True):
    opener = urllib.request.build_opener(NoRedirect(), urllib.request.HTTPSHandler(context=ssl.create_default_context()))
    chain, seen = [], set()
    for _ in range(6):
        u = urllib.parse.urlsplit(url)
        if u.scheme != "https" or u.hostname not in HOSTS[source] or u.username or u.password or u.port not in (None, 443) or u.fragment:
            raise ValueError(f"untrusted destination: {u.scheme}://{u.hostname}")
        if url in seen:
            raise ValueError("redirect loop")
        seen.add(url)
        req = urllib.request.Request(url, headers={"User-Agent": "GravityDefied-catalog-audit/1.0", "Accept-Encoding": "identity", "Accept": "application/octet-stream, */*;q=0.1"})
        try:
            res = opener.open(req, timeout=15)
        except urllib.error.HTTPError as ex:
            res = ex
        with res:
            code = res.code
            chain.append({"status": code, "host": u.hostname, "path": u.path})
            if code in (301,302,303,307,308):
                location = res.headers.get("Location")
                if not location: raise ValueError(f"redirect without Location: {chain}")
                url = urllib.parse.urljoin(url, location)
                target = urllib.parse.urlsplit(url)
                chain[-1]["redirect_host"] = target.hostname
                chain[-1]["redirect_scheme"] = target.scheme
                chain[-1]["redirect_path"] = target.path
                # Known legacy GDTR redirect only: try the exact static path via HTTPS, never HTTP.
                if source=="GDTR" and target.scheme=="http" and target.hostname=="static.gdtr.net" and target.port in (None,80) and not target.username and not target.password:
                    url=urllib.parse.urlunsplit(("https","static.gdtr.net",target.path,target.query,""))
                    chain[-1]["https_upgrade"]=True
                if verbose: print("REDIRECT", source, json.dumps(chain[-1]), flush=True)
                continue
            if code != 200: raise ValueError(f"HTTP {code}: {chain}")
            if not allow_html and "text/html" in res.headers.get("Content-Type","").lower(): raise ValueError(f"HTML instead of MRG: {chain}")
            data = res.read(max_bytes + 1)
            if not data or len(data)>max_bytes: raise ValueError("empty or oversized response")
            length = res.headers.get("Content-Length")
            if length and int(length)!=len(data): raise ValueError("incomplete response")
            return data, chain
    raise ValueError(f"redirect limit: {chain}")

def geometry(data, track_hashes=None):
    """Same structural constraints as the app; fingerprint ignores names and record encoding.
    Group and track order and start/finish markers are preserved, as are usable geometry points."""
    p=0
    def read(fmt, end=None):
        nonlocal p
        n=struct.calcsize(fmt)
        if p+n>(len(data) if end is None else end): raise ValueError("truncated")
        result=struct.unpack_from(fmt,data,p); p+=n
        return result[0] if len(result)==1 else result
    groups=[]; pointers=[]
    for group in range(4):
        if group==3 and p==min(pointers,default=len(data)):
            groups.append([]); break
        count=read(">i")
        if not (0<=count<=16384) or group<3 and count==0: raise ValueError("track count")
        offsets=[]
        for _ in range(count):
            off=read(">i")
            if not (0<=off<len(data)): raise ValueError("offset")
            end=data.find(b"\0",p,min(p+40,len(data)))
            if end<0: raise ValueError("track name")
            p=end+1; offsets.append(off); pointers.append(off)
            if p>min(pointers): raise ValueError("header overlap")
        groups.append(offsets)
    if p>min(pointers): raise ValueError("header overlap")
    digests={}
    sorted_offsets=sorted(set(pointers))
    for j,off in enumerate(sorted_offsets):
        p=off; end=sorted_offsets[j+1] if j+1<len(sorted_offsets) else len(data)
        marker=read(">B",end)
        if marker==50:
            for _ in range(20): read(">B",end)
        sx,sy,fx,fy=read(">iiii",end)
        if fx<=sx: raise ValueError("marker order")
        n=read(">H",end)
        if not 2<=n<=32767: raise ValueError("point count")
        x,y=read(">ii",end); points=[]
        for i in range(n):
            if i:
                d=read(">b",end)
                if d==-1: x,y=read(">ii",end)
                else: x+=d; y+=read(">b",end)
            if not (-32768<=x<=32767 and -32768<=y<=32767): raise ValueError("coordinate")
            if not points or x>points[-1][0]: points.append((x,y))
        if len(points)<2: raise ValueError("insufficient points")
        h=hashlib.sha256(struct.pack(">iiiii",sx,sy,fx,fy,len(points)))
        for x,y in points: h.update(struct.pack(">ii",x,y))
        digests[off]=h.digest()
    h=hashlib.sha256(b"GD-MRG-GEOMETRY-v1")
    for group in groups:
        h.update(struct.pack(">i",len(group)))
        for off in group:
            h.update(digests[off])
            if track_hashes is not None: track_hashes.append(digests[off].hex())
    return [len(group) for group in groups],h.hexdigest()

def main():
    report=[]
    for source, urls in SAMPLES.items():
        for url in urls:
            item={"source":source,"url":url}
            try:
                data, chain=fetch(source,url)
                counts, fingerprint=geometry(data)
                item.update(ok=True, bytes=len(data), sha256=hashlib.sha256(data).hexdigest(), geometry=fingerprint, counts=counts, chain=chain)
            except Exception as e:
                item.update(ok=False,error=str(e))
            report.append(item)
            print("PROBE",json.dumps(item,ensure_ascii=False),flush=True)
            time.sleep(.4)
    with open("mrg-source-probe.json","w",encoding="utf-8") as f: json.dump(report,f,indent=2,ensure_ascii=False)
    for source in SAMPLES:
        results=[i for i in report if i["source"]==source]
        print("SOURCE",source,sum(i["ok"] for i in results),"/",len(results),flush=True)
    if not all(any(i["ok"] for i in report if i["source"]==s) for s in SAMPLES):
        raise SystemExit("One or more sources have no validated downloadable sample; do not activate them.")
if __name__=="__main__": main()
