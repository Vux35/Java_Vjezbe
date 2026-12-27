#!/usr/bin/env python3
"""Binds lives/*.txt into world/lives.json, and complains about anything that does not agree with the record.

A life starts with a line "@id". People are written Name#id or Name Surname#id.
A paragraph that starts with "> " is a note in the margin by Iva, who typed the book.
"""
import collections
import glob
import json
import os
import re
import sys
from datetime import date, timedelta

HERE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
people = json.load(open(f"{HERE}/world/people.json"))
events = json.load(open(f"{HERE}/world/events.json"))
year = lambda d: (date(1726, 1, 1) + timedelta(days=d)).year
known = collections.defaultdict(set)
for e in events:
    for i in e.get("who", []):
        known[i].add(year(e["day"]))
BANNED = r"—|–|\bdelve|tapestry|testament to|pivotal|serves as|Moreover|Furthermore|in conclusion|important to note|let that sink|nestled|bustling|whisper of|echoes of|[Ss]omething shifted|couldn't help but|a mix of|\[|\]|Vukas\b|Vukčević"
OLD = {(256, 1760), (355, 1766), (481, 1760), (683, 1766), (711, 1726), (742, 1956)}  # years from long before somebody's life that are meant
faults, lives, words = [], {}, 0
for f in sorted(glob.glob(f"{HERE}/lives/*.txt")):
    for block in re.split(r"^@", open(f).read(), flags=re.M)[1:]:
        head, _, body = block.partition("\n")
        key = head.strip()
        body = body.strip()
        key = int(key) if key.isdigit() else key
        if key in lives:
            faults.append(f"{f}: {key} twice")
        if isinstance(key, int) and key >= len(people):
            faults.append(f"{f}: nobody is {key}")
            continue

        def link(m):
            i = int(m[3])
            if i >= len(people):
                faults.append(f"@{key}: {m[0]} is nobody")
                return m[0]
            q = people[i]
            if m[2] == q["name"]:
                return (m[1] or "") + f"[{q['name']}|{i}]"
            if (m[1] or "").strip() == q["name"] and m[2] in (q["clan"], q.get("later")):
                return f"[{q['name']} {m[2]}|{i}]"
            faults.append(f"@{key}: {m[0]} is really {q['name']} {q['clan']}")
            return m[0]

        text = re.sub(r"(\w+ )?(\w+)#(\d+)", link, body)
        if "#" in text:
            faults.append(f"@{key}: loose # in {text[max(0, text.index('#') - 20):text.index('#') + 12]!r}")
        for m in re.finditer(BANNED, re.sub(r"\[[^\]]+\|\d+\]", "", text)):
            faults.append(f"@{key}: {m[0]!r}")
        if isinstance(key, int):
            p = people[key]
            a, b = year(p["born"]) - 60, 2026
            for y in map(int, re.findall(r"(?<![\d.])(1[6-9]\d\d|20\d\d)(?!\d)", text)):
                if not a <= y <= b and (key, y) not in OLD:
                    faults.append(f"@{key}: the year {y} is far from {p['name']}'s life")
            if f"|{key}]" in text:
                faults.append(f"@{key}: links to itself")
        words += len(text.split())
        lives[key] = text
missing = [p["id"] for p in people if p["id"] not in lives]
order = sorted(lives, key=lambda k: (isinstance(k, str), k))
with open(f"{HERE}/world/lives.json", "w") as out:
    out.write("[\n" + ",\n".join(json.dumps({"id": k, "text": lives[k]}, ensure_ascii=False) for k in order) + "\n]\n")
print(f"{len(lives)} lives, {words} words, {len(missing)} still to write" + (f", next {missing[0]}" if missing else ""))
for x in faults:
    print("  ", x)
sys.exit(1 if faults else 0)
