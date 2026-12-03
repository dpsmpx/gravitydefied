#!/usr/bin/env python3
"""Summarize only known numeric GDPerf samples, never copy raw logs or identifiers."""
import argparse
import collections
import re
import sys

# Accept the documented threadtime format, brief/tag formats and bare test samples.
# Do not interpret text embedded in another tag's message as a GDPerf event.
PREFIX = re.compile(r"^\s*(?:(?:\d{4}-)?\d{2}-\d{2}\s+\d{2}:\d{2}:\d{2}\.\d{3,6}"
                    r"\s+\d+\s+\d+\s+[VDIWEF]\s+|[VDIWEF]/)?"
                    r"GDPerf(?:\s*\(\s*\d+\s*\))?\s*:\s*")
STAGE = re.compile(r"^(physics step|game frame gap|game draw|menu frame gap|menu draw|"
                   r"attempt start|speedrun next transition|score read|score write|score clear|"
                   r"progress write|arcade restore|editor restore|pack prepare|pack publish|"
                   r"reset prepare|reset publish|language publish|palette publish|"
                   r"menu prepare type=([0-4])|outcome (FINISH|CRASH|ABANDONED)) ms=(\d{1,12})"
                   r"(?: replay ms=(\d{1,12}) statistics ms=(\d{1,12}))?\s*$")

def summarize(lines):
    buckets = collections.defaultdict(lambda: [0, 0, 0])

    def add(stage, duration):
        count, total, maximum = buckets[stage]
        value = int(duration)
        buckets[stage] = [count + 1, total + value, max(maximum, value)]

    for line in lines:
        prefix = PREFIX.search(line)
        if not prefix:
            continue
        match = STAGE.fullmatch(line[prefix.end():].strip())
        if not match:
            continue
        stage, _, outcome, duration, replay, statistics = match.groups()
        if not outcome and replay is not None:
            continue
        add(stage, duration)
        if outcome and replay is not None:
            add(stage + " replay", replay)
            add(stage + " statistics", statistics)
    return {stage: (count, round(total/count, 1), maximum)
            for stage, (count, total, maximum) in sorted(buckets.items())}

def main(argv=None):
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("log", nargs="?", help="logcat capture (default: stdin)")
    args = cli.parse_args(argv)
    if args.log:
        with open(args.log, encoding="utf-8", errors="replace") as stream:
            summary = summarize(stream)
    else:
        summary = summarize(sys.stdin)
    print("GDPerf reported slow samples only (rate limited; not all frames)")
    print("stage | samples | mean_ms | max_ms")
    for stage, (count, mean, maximum) in summary.items():
        print(f"{stage} | {count} | {mean:.1f} | {maximum}")
    if not summary:
        print("No matching samples; check capture and exercise scenarios. This does not prove absence of stalls.")

if __name__ == "__main__":
    main()
