#!/usr/bin/env python3
"""Everything the record knows about somebody, short enough to write from.

    dossier.py WORLD 120 160        people 120 to 159
    dossier.py WORLD 23 301 =       exactly these
"""
import json
import re
import sys
from datetime import date, timedelta

world = sys.argv[1]
people, events, houses, things, songs = (json.load(open(f"{world}/{n}.json")) for n in ("people", "events", "houses", "things", "songs"))
BASE = date(1726, 1, 1)
TRAITS = "wide-faced long-faced heavy-jawed long-chinned long-nosed wide-nosed hook-nosed big-eyed wide-eyed slant-eyed thick-browed high-browed full-lipped wide-mouthed big-eared high-cheeked dark-skinned curly freckled tall broad".split()
AGAINST = "narrow-faced short-faced fine-jawed small-chinned short-nosed narrow-nosed straight-nosed small-eyed close-eyed droop-eyed thin-browed flat-browed thin-lipped small-mouthed small-eared flat-cheeked pale straight-haired clear-skinned short slight".split()
TEMPER = "stubborn warm restless brave witty gloomy pious thrifty voice hands vigour twins".split()
THINGS = {t["key"]: t for t in things}
stone = {who: [] for _, _, who in THINGS["stonelog"]["log"]}
for day, cm, who in THINGS["stonelog"]["log"]:
    stone[who].append((day, cm))
SKIP = {"birth", "marriage", "married_in", "love", "met", "fell_ill", "tree_planted"}


def d(day):
    return BASE + timedelta(days=day)


def years(a, b):
    a, b = d(a), d(b)
    return b.year - a.year - ((b.month, b.day) < (a.month, a.day))


def tag(i):
    p = people[i]
    return f"{p['name']}#{i}"


def text(e):
    return re.sub(r"\[([^\]|]+)\|(\d+)\]", lambda m: f"{m[1].split()[0]}#{m[2]}", e.get("text", ""))


def traits(p):
    f = [(int(c, 36) - 17.5) / 6 for c in p["face"]]
    t = [(int(c, 36) - 17.5) / 6 for c in p["temper"]]
    looks = sorted(((abs(v), TRAITS[i] if v > 0 else AGAINST[i]) for i, v in enumerate(f)), reverse=True)
    kind = sorted(((abs(v), v, TEMPER[i]) for i, v in enumerate(t[:-1])), reverse=True)
    return ", ".join(n for v, n in looks[:4] if v > 0.9), " ".join(f"{n}{v:+.1f}" for a, v, n in kind[:5] if a > 0.7)


def told(i):
    p = people[i]
    end = p.get("died", 109933)
    out = []
    head = f"## {i} {p['name']} {p['clan']}" + (f" (later {p['later']})" if "later" in p else "") + f" {p['sex']} {d(p['born'])}"
    head += f" to {d(p['died'])}, {years(p['born'], p['died'])}, {p.get('cause', '?')}" if "died" in p else (" MISSING" if p.get("missing") else " LIVING, " + str(years(p["born"], 109933)))
    if "from" in p:
        head += f", from {p['from']}"
    if "gone" in p:
        head += f", gone to {p['gone']}"
    out.append(head)
    fam = []
    if "mother" in p or "father" in p:
        ps = [p[k] for k in ("mother", "father") if k in p]
        kids = [q["id"] for q in people if any(q.get(k) == p.get(k) for k in ("mother", "father") if k in p) and q["born"] <= 109933]
        fam.append("of " + " & ".join(tag(q) for q in ps) + f", {kids.index(i) + 1} of {len(kids)}")
    if "sire" in p:
        fam.append(f"REALLY by {tag(p['sire'])}")
    if "godparent" in p:
        fam.append("god " + tag(p["godparent"]))
    gods = [q["id"] for q in people if q.get("godparent") == i]
    if gods:
        fam.append("godchildren " + " ".join(tag(q) for q in gods[:6]) + (f" +{len(gods) - 6}" if len(gods) > 6 else ""))
    if fam:
        out.append("; ".join(fam))
    for q, a, b in p.get("wed", []):
        e = [x for x in events if x["kind"] in ("marriage", "married_in", "elopement") and q in x["who"][:2] and i in x["who"][:2]]
        how = ""
        if e and e[0].get("why"):
            c = events[e[0]["why"][0][0]]
            how = f" ({c['kind']} {d(c['day']).year}" + (f" {c['what']}" if c.get("what") else "") + ")"
        out.append(f"wed {tag(q)} {people[q]['clan']} {d(a)} aged {years(p['born'], a)}{how}, " + ("until " + str(d(b)) if b >= 0 else "still") + f", {people[q].get('cause', '')}")
    kids = [q for q in people if q.get("mother") == i or q.get("father") == i]
    if kids:
        out.append("children: " + ", ".join(f"{tag(q['id'])} {d(q['born']).year}-" + (f"{d(q['died']).year}" + (f"({years(q['born'], q['died'])}, {q.get('cause', '')})" if q["died"] - q["born"] < 365 * 25 else "") if "died" in q else "") for q in kids))
    looks, temper = traits(p)
    out.append(f"{p.get('craft', '-')}; {p.get('hair')} hair, {p.get('eyes')} eyes; {looks or 'plain'}; {temper}" + (f"; MARKS {', '.join(p['marks'])}" if "marks" in p else ""))
    at = []
    for k, (day, h) in enumerate(p.get("at", [])):
        if h >= 0:
            to = p["at"][k + 1][0] if k + 1 < len(p["at"]) else end
            dark = houses[h].get("dark")
            at.append(f"h{h}" + (f"/dark{dark[1] - dark[0]}" if dark else "") + f" {d(day).year}-{d(to).year}")
        elif day < end:
            at.append(f"away {d(day).year}")
    if at:
        out.append("homes " + ", ".join(at))
    if "song" in p:
        s = songs[p["song"]]
        out.append("sings " + " ".join(s["verses"]))
    kept = [f"{t['name']} {d(a).year}-" + (str(d(t['keepers'][k + 1][0]).year) if k + 1 < len(t["keepers"]) else "") for t in things for k, (a, q) in enumerate(t.get("keepers", [])) if q == i]
    if kept:
        out.append("kept " + ", ".join(kept))
    if i in stone:
        out.append("moved the stone " + ", ".join(f"{d(a)}: to {cm:+d} cm" for a, cm in stone[i]))
    for e in events:
        if i not in e.get("who", []):
            continue
        k = e["kind"]
        if k == "stopped" or k in SKIP and not (k == "fell_ill" and e["who"][0] == i) and not (k == "love" and e["who"][0] == i) and not e.get("secret"):
            continue
        if k == "death" and e["who"][0] != i:
            continue
        s = text(e)
        if k == "fell_ill":
            s = f"ill: {e.get('what', '')}"
        why = [events[c] for c, _ in e.get("why", [])]
        because = "; ".join(f"{c['kind']} {d(c['day']).year}" for c in why if c["kind"] not in ("marriage",))
        out.append(f"{d(e['day'])} [{years(p['born'], e['day'])}] {k}{' SECRET' if e.get('secret') else ''}: {s}" + (f"  <- {because}" if because and k not in ("fell_ill",) else ""))
    return "\n".join(out)


if __name__ == "__main__":
    a = sys.argv[2:]
    ids = [int(x) for x in a[:-1]] if a[-1] == "=" else range(int(a[0]), min(int(a[1]), len(people)))
    print("\n\n".join(told(i) for i in ids))
