#!/usr/bin/env python3
"""Build a metadata-only catalog from actual validated MRG downloads.

No MRG bodies are committed. One network worker per source, bounded reads,
no HTTP downgrade, no off-origin redirects, no mass parallel requests.
The same geometry digest is independently computed by MrgValidator.java.
"""
import collections
import concurrent.futures
import hashlib
import html
import json
import math
import pathlib
import re
import time
from html.parser import HTMLParser
from urllib.parse import urlsplit, parse_qs

from mrg_source_audit import PIN, SAMPLES, fetch, geometry

ASSETS=pathlib.Path("app/src/main/assets")
RAW=f"https://raw.githubusercontent.com/MihailPreis/Wheelie/{PIN}/mods-src"
SOURCES=("GDTR","Wheelie","GDmod")
LABEL={"GDTR":"GDTR","Wheelie":"WHEELIE","GDmod":"GDMOD"}
HEADER="# GD-MRG-CATALOG-v1"
DELAY=.45

def get(source,url,limit=16*1024*1024,html_ok=False):
    data,_=fetch(source,url,limit,allow_html=html_ok,verbose=False)
    return data

def clean(value,fallback=""):
    text=" ".join(str(value or "").split()).strip()
    return (text or fallback)[:512]

def metadata(item):
    author=item.get("author","")
    if isinstance(author,dict): author=author.get("name","")
    id=int(item["id"])
    if id<=0: raise ValueError("invalid catalog ID")
    return {"id":id,"name":clean(item.get("name"),f"MRG {id}"),"author":clean(author)}

def wheelie_catalog():
    known={}
    for line in (ASSETS/"mrg-mirror-index.tsv").read_text(encoding="ascii").splitlines():
        id,size,sha=line.split("\t")
        known[int(id)]=(int(size),sha)
    data=json.loads(get("Wheelie",RAW+"/catalog.json",4*1024*1024))
    items={int(item["id"]):metadata(item) for item in data}
    missing=set(known)-set(items)
    if missing: raise ValueError(f"{len(missing)} mirror entries lack metadata")
    out={}
    for id, (size,sha) in known.items():
        out[id]=dict(items[id],url=f"{RAW}/packs/{id}.mrg",git_size=size,git_sha=sha)
    return items,out

def gdtr_catalog(known):
    # The pinned mirror preserves original GDTR IDs. Add current live entries
    # from all documented sort orders, which may have overlapping pages.
    entries={id:dict(item) for id,item in known.items()}
    seen=set(); listing_errors=[]; reported=0
    for sort in ("popular","oldest","recent","tracks"):
        offset=0; total=None
        while total is None or offset<total:
            if offset>=10000: raise ValueError("GDTR catalog exceeds safety limit")
            try:
                status,body=json.loads(get("GDTR",f"https://gdtr.net/api.php?v=2&method=getLevels&sort={sort}&offset={offset}&limit=100",4*1024*1024))
                if status!="ok" or not isinstance(body.get("items"),list): raise ValueError("invalid API response")
                total=int(body["count"]);reported=max(reported,total)
                if total<0 or total>10000: raise ValueError("invalid API count")
                for raw in body["items"]:
                    item=metadata(raw);entries[item["id"]]=item;seen.add(item["id"])
            except Exception as e:
                listing_errors.append(f"{sort}:{offset}: {type(e).__name__}: {e}")
                break
            offset+=100;time.sleep(DELAY)
        if reported and len(seen)>=reported: break
    print("GDTR discovery",json.dumps({"live_ids":len(seen),"reported":reported,"known_union":len(entries),"errors":listing_errors[:8]},ensure_ascii=False),flush=True)
    for id,item in entries.items():
        # Direct HTTPS static URL was proven by the source audit. Avoid an
        # unnecessary redirect for every audit request; app verifies redirect too.
        item["url"]=f"https://static.gdtr.net/tracks/{id}.mrg"
    return entries,{"live_ids":len(seen),"reported":reported,"listing_errors":listing_errors,"known_union":len(entries)}

class GdmodRows(HTMLParser):
    def __init__(self):
        super().__init__(convert_charrefs=True);self.rows=[];self.row=None;self.cell=None;self.id=None
    def handle_starttag(self,tag,attrs):
        if tag=="tr":
            self.row=[];self.cell=None;self.id=None
        elif tag=="td" and self.row is not None:
            self.cell=[]
        elif tag=="a" and self.row is not None:
            link=dict(attrs).get("href","")
            u=urlsplit(html.unescape(link));q=parse_qs(u.query)
            if q.get("get")==["levels.mrg"] and len(q.get("id",[]))==1 and q["id"][0].isdigit():
                if not u.hostname or u.hostname in ("gdmod.ru","www.gdmod.ru"):
                    self.id=int(q["id"][0])
    def handle_data(self,data):
        if self.cell is not None:self.cell.append(data)
    def handle_endtag(self,tag):
        if tag=="td" and self.row is not None and self.cell is not None:
            self.row.append(clean("".join(self.cell)));self.cell=None
        elif tag=="tr" and self.row is not None:
            if self.id and len(self.row)>=3:
                self.rows.append({"id":self.id,"name":clean(self.row[0],f"MRG {self.id}"),"author":self.row[2],"url":f"https://gdmod.ru/?get=levels.mrg&id={self.id}"})
            self.row=None;self.cell=None;self.id=None

def gdmod_catalog():
    out={};pages=1;reported=None
    for page in range(500):
        if page>=pages:break
        data=get("GDmod",f"https://gdmod.ru/tracks/page/{page}/?onpage=20",4*1024*1024,True)
        try: html_text=data.decode("utf-8")
        except UnicodeDecodeError: html_text=data.decode("windows-1251",errors="replace")
        parser=GdmodRows();parser.feed(html_text)
        if page==0:
            # Pagination links are more robust than locale-dependent title.
            numbers=[int(n) for n in re.findall(r"/tracks/page/(\d+)/",html_text)]
            pages=max(numbers,default=0)+1
            if pages<2: raise ValueError("GDmod pagination not found")
            found=re.search(r"(?:Levels collection|Коллекция уровней|Коллекция трасс)\s*\((\d+)\)",html_text,re.I)
            if found:reported=int(found.group(1));pages=max(pages,math.ceil(reported/20))
            if pages>500:raise ValueError("GDmod pagination exceeds limit")
        if not parser.rows:raise ValueError(f"No GDmod rows on page {page}")
        for item in parser.rows:out[item["id"]]=item
        time.sleep(DELAY)
    if not out:raise ValueError("Empty GDmod catalog")
    print("GDmod discovery",json.dumps({"pages":pages,"reported":reported,"unique_ids":len(out)}),flush=True)
    return out,{"pages":pages,"reported":reported,"unique_ids":len(out)}

def source_scan(source, candidates):
    valid=[];rejected=[];errors=collections.Counter()
    for pos,(id,item) in enumerate(sorted(candidates.items()),1):
        try:
            data=get(source,item["url"])
            if source=="Wheelie":
                blob=hashlib.sha1(f"blob {len(data)}\0".encode("ascii")+data).hexdigest()
                if len(data)!=item["git_size"] or blob!=item["git_sha"]:raise ValueError("pinned blob checksum mismatch")
            counts,geom=geometry(data)
            row=[LABEL[source],str(id),str(len(data)),hashlib.sha256(data).hexdigest(),geom,*map(str,counts),item["name"],item["author"]]
            if len(row)!=11 or any("\t" in s or "\n" in s or "\r" in s for s in row):raise ValueError("invalid row")
            valid.append(row)
        except Exception as e:
            reason=str(e).split(":")[0][:160];errors[reason]+=1
            rejected.append({"id":id,"reason":str(e)[:512]})
        if pos%100==0 or pos==len(candidates):
            print("SCAN",source,pos,"/",len(candidates),"valid",len(valid),"rejected",len(rejected),flush=True)
        time.sleep(DELAY)
    return valid,rejected,dict(errors)

def main():
    # A source must first return at least one actual valid sample over HTTPS.
    probes={}
    for source in SOURCES:
        results=[]
        for url in SAMPLES[source]:
            try:
                data=get(source,url);counts,geom=geometry(data)
                results.append({"url":url,"ok":True,"bytes":len(data),"sha256":hashlib.sha256(data).hexdigest(),"geometry":geom})
            except Exception as e:results.append({"url":url,"ok":False,"error":str(e)})
            time.sleep(DELAY)
        probes[source]=results
        if not any(r["ok"] for r in results):raise ValueError(f"{source}: no valid HTTPS sample, index not published")
    known,wheelie=wheelie_catalog()
    with concurrent.futures.ThreadPoolExecutor(max_workers=2) as pool:
        a=pool.submit(gdtr_catalog,known);b=pool.submit(gdmod_catalog)
        gdtr,gdtr_discovery=a.result();gdmod,gdmod_discovery=b.result()
    inventories={"GDTR":gdtr,"Wheelie":wheelie,"GDmod":gdmod}
    if any(not items for items in inventories.values()):raise ValueError("Empty source inventory")
    # Independent sequential worker per host; no aggressive request bursts.
    with concurrent.futures.ThreadPoolExecutor(max_workers=3) as pool:
        results={source:pool.submit(source_scan,source,items) for source,items in inventories.items()}
        scans={source:future.result() for source,future in results.items()}
    rows=[];summary={};rejected={}
    for source,(valid,bad,errors) in scans.items():
        if not valid:raise ValueError(f"{source}: no validated packs")
        rows.extend(valid);rejected[source]=bad
        summary[source]={"candidates":len(inventories[source]),"validated":len(valid),"rejected":len(bad),"reasons":errors}
    unique={r[4] for r in rows};raw={r[3] for r in rows}
    by_geometry=collections.defaultdict(set)
    for row in rows:by_geometry[row[4]].add(row[0])
    report={"version":1,"mirror_commit":PIN,"probes":probes,"discovery":{"GDTR":gdtr_discovery,"GDmod":gdmod_discovery},
            "sources":summary,"verified_source_files":len(rows),"unique_binary_files":len(raw),"unique_packs":len(unique),
            "deduplicated_rows":len(rows)-len(unique),"cross_source_packs":sum(len(s)>1 for s in by_geometry.values())}
    print("CATALOG_SUMMARY",json.dumps(report,ensure_ascii=False),flush=True)
    pathlib.Path("catalog-audit").mkdir(exist_ok=True)
    pathlib.Path("catalog-audit/rejected.json").write_text(json.dumps(rejected,ensure_ascii=False,indent=2),encoding="utf-8")
    pathlib.Path("catalog-audit/report.json").write_text(json.dumps(report,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
    rows.sort(key=lambda row:(row[4],row[0],int(row[1])))
    # Output only after all three sources have independently passed.
    (ASSETS/"mrg-catalog-v1.tsv").write_text(HEADER+"\n"+"\n".join("\t".join(r) for r in rows)+"\n",encoding="utf-8")

if __name__=="__main__":main()
