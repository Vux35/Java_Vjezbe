#!/usr/bin/env python3
"""Everything the record knows about somebody, short enough to write from.

    dossier.py 120 160        people 120 to 159
    dossier.py 23 301 =       exactly these
"""
import collections
import json
import os
import re
import sys
from datetime import date, timedelta

WORLD = os.environ.get("WORLD", os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "world"))
people, events, houses, things, songs, trees = (json.load(open(f"{WORLD}/{n}.json")) for n in ("people", "events", "houses", "things", "songs", "trees"))
BASE = date(1726, 1, 1)
LAST = 109933
TRAITS = "wide-faced long-faced heavy-jawed long-chinned long-nosed wide-nosed hook-nosed big-eyed wide-set-eyes slant-eyed thick-browed high-browed full-lipped wide-mouthed big-eared high-cheeked dark-skinned curly freckled tall broad".split()
AGAINST = "narrow-faced short-faced fine-jawed small-chinned short-nosed narrow-nosed straight-nosed small-eyed close-set-eyes droop-eyed thin-browed flat-browed thin-lipped small-mouthed small-eared flat-cheeked pale straight-haired clear-skinned short slight".split()
TEMPER = "stubborn warm restless brave witty gloomy pious thrifty voice hands vigour".split()
OPPOSITE = "yielding cold settled timid humourless cheerful irreverent openhanded tuneless clumsy frail".split()
THINGS = {t["key"]: t for t in things}
stone = collections.defaultdict(list)
for day, cm, who in THINGS["stonelog"]["log"]:
    stone[who].append((day, cm))
kids = collections.defaultdict(list)
for q in people:
    for k in ("mother", "father"):
        if k in q:
            kids[q[k]].append(q)
mine = collections.defaultdict(list)
for e in events:
    for i in set(e.get("who", [])):
        mine[i].append(e)


def shape(t):
    return re.sub(r"\d+", "9", re.sub(r"\[[^\]]+\]", "X", t))


often = collections.Counter((e["kind"], shape(e.get("text", ""))) for e in events)

# ancestors of the last child, and the people the recorded song came through
line = set()
todo = [742]
while todo:
    i = todo.pop()
    if i in line:
        continue
    line.add(i)
    todo += [people[i][k] for k in ("mother", "father", "grandmother", "grandfather") if k in people[i]]
came = set()
rec = next(e for e in events if e["kind"] == "collector")["who"][0]
todo = [people[rec]["song"], people[740]["song"]]
while todo:
    s = songs[todo.pop()]
    if s["id"] in came:
        continue
    came.add(s["id"])
    todo += [s[k] for k in ("from", "also") if k in s]
singers = {songs[s]["who"] for s in came}
photo = set(next(e for e in events if e["kind"] == "photograph")["who"])


def d(day):
    return BASE + timedelta(days=day)


def years(a, b):
    a, b = d(a), d(b)
    return b.year - a.year - ((b.month, b.day) < (a.month, a.day))


def tag(i):
    return f"{people[i]['name']}#{i}"


def text(e):
    return re.sub(r"\[([^\]|]+)\|(\d+)\]", lambda m: f"{m[1].split()[0]}#{m[2]}", e.get("text", ""))


def traits(p):
    f = [(int(c, 36) - 17.5) / 6 for c in p["face"]]
    t = [(int(c, 36) - 17.5) / 6 for c in p["temper"]]
    looks = sorted(((abs(v), TRAITS[i] if v > 0 else AGAINST[i]) for i, v in enumerate(f)), reverse=True)
    kind = sorted(((abs(v), TEMPER[i] if v > 0 else OPPOSITE[i]) for i, v in enumerate(t[:11])), reverse=True)
    return ", ".join(n for v, n in looks[:3] if v > 1.1), ", ".join(n + ("!" if v > 1.7 else "") for v, n in kind[:4] if v > 0.8)


def end_of(q):
    return f"†{years(q['born'], q['died'])} {q.get('cause', '')}" if "died" in q and q["died"] - q["born"] < 365 * 20 else ""


def told(i):
    p = people[i]
    end = p.get("died", LAST)
    age = years(p["born"], end)
    flags = [n for n, s in (("LINE", line), ("SONGWAY", singers), ("PHOTO", photo)) if i in s]
    head = f"## {i} {p['name']} {p['clan']}" + (f">{p['later']}" if "later" in p else "") + f" {p['sex']} {d(p['born'])}"
    head += f" † {d(p['died'])} ({age}) {p.get('cause', '?')}" if "died" in p else (" MISSING" if p.get("missing") else f" LIVING ({age})")
    head += (f" from {p['from']}" if "from" in p else "") + (f" gone:{p['gone']}" if "gone" in p else "") + (" " + " ".join(flags) if flags else "")
    out = [head]
    fam = []
    ps = [p[k] for k in ("mother", "father") if k in p]
    if ps:
        sibs = [q for q in people if any(q.get(k) == p.get(k) for k in ("mother", "father") if k in p)]
        fam.append("of " + "&".join(tag(q) for q in ps) + f" {[q['id'] for q in sibs].index(i) + 1}/{len(sibs)}")
    if "grandmother" in p:
        fam.append(f"grandmother {tag(p['grandmother'])}")
    if "sire" in p:
        fam.append(f"REALLY by {tag(p['sire'])}")
    if "godparent" in p and age > 3:
        fam.append("god " + tag(p["godparent"]))
    for q, a, b in p.get("wed", []):
        e = [x for x in mine[i] if x["kind"] in ("marriage", "married_in", "elopement") and q in x["who"][:2]]
        how = ""
        if e and e[0].get("why"):
            c = events[e[0]["why"][0][0]]
            how = "" if c["kind"] in ("stopped", "marriage", "met") else f" after {c['kind']} {d(c['day']).year}" if c["kind"] != "love" else f" love {d(c['day']).year}"
        fam.append(f"WED {tag(q)} {people[q]['clan']}{' from ' + people[q]['from'] if 'from' in people[q] else ''} {d(a).year} at {years(p['born'], a)}{how}" + (f" till {d(b).year}" if b >= 0 and b < end - 40 else ""))
    if kids[i]:
        fam.append(f"{len(kids[i])} kids: " + ", ".join(f"{tag(q['id'])} {d(q['born']).year % 100:02}{end_of(q)}" for q in kids[i]))
    if fam:
        out.append("; ".join(fam))
    if age >= 4:
        looks, temper = traits(p)
        out.append(f"{p.get('craft', '-')}; {p.get('hair')}/{p.get('eyes')}; {looks or 'plain'}; {temper or 'even'}" + (f"; *{', '.join(p['marks'])}*" if "marks" in p else ""))
        at = []
        for k, (day, h) in enumerate(p.get("at", [])):
            if h >= 0:
                dark = houses[h].get("dark")
                at.append(f"h{h}{'(dark ' + str(dark[1] - dark[0]) + ')' if dark else '(sun)'} {d(day).year}")
        bits = [" > ".join(at)] if at and age > 12 else []
        if "song" in p:
            s = songs[p["song"]]
            bits.append("sings " + "+".join(s["verses"]) + (f" from {tag(songs[s['from']]['who'])}" if "from" in s and songs[s["from"]]["who"] != i else ""))
        kept = [f"{t['key']} {d(a).year}-{d(t['keepers'][k + 1][0]).year if k + 1 < len(t['keepers']) else ''}" for t in things for k, (a, q) in enumerate(t.get("keepers", [])) if q == i and t["key"] != "cradle"]
        if kept:
            bits.append("KEPT " + ", ".join(kept))
        if bits:
            out.append("; ".join(bits))
    if age < 1:
        return " | ".join(out)
    row = []
    letters = collections.OrderedDict()
    settled = {}
    for e in mine[i]:
        if e["kind"] in ("reconciled", "godfather_peace"):
            settled.setdefault(frozenset(e["who"][:2]), []).append(e)
    for e in mine[i]:
        k, who = e["kind"], e["who"]
        y = f"{d(e['day']).year}.{d(e['day']).month}"
        rare = often[(k, shape(e.get("text", "")))] < 5
        others = [q for q in who[:3] if q != i]
        O = tag(others[0]) if others else ""
        first = who[0] == i
        s = None
        if k in ("stopped", "birth", "marriage", "met", "death", "sun_gone", "sun_back", "pass_closed", "electricity", "earthquake", "tonight", "house_empty", "photograph", "helicopter"):
            if k == "house_empty" and rare and first:
                s = text(e)
            elif k == "marriage" and rare and first:
                s = text(e)
        elif k == "quarrel":
            peace = next((r for r in settled.get(frozenset(who[:2]), []) if r["day"] > e["day"]), None)
            s = (f"Q {text(e)}" if rare else f"q:{e.get('what')} {'with' if first else 'by'} {O}")
            if peace:
                settled[frozenset(who[:2])].remove(peace)
                s += f" >>{d(peace['day']).year} " + (text(peace) if often[(peace["kind"], shape(peace["text"]))] < 5 else f"({peace.get('what') or peace['kind']})")
        elif k in ("reconciled",):
            continue
        elif k == "love":
            if e.get("secret"):
                s = f"SECRET with {O}: {text(e)}"
            elif not any(q == others[0] for q, _, _ in p.get("wed", [])):
                s = f"love, unmarried: {text(e)}"
            elif rare and first:
                s = text(e)
        elif k == "friendship":
            s = f"friends {O}" + (f": {text(e)}" if rare else "")
        elif k == "help" and not rare:
            letters.setdefault((k, O, first), []).append(y[:4])
            continue
        elif k == "help":
            s = (f"gave to {O}" if first else f"helped by {O}") + f": {text(e)}"
        elif k == "hunger" and not rare:
            letters.setdefault((k, "", True), []).append(y[:4])
            continue
        elif k == "hunger":
            s = f"HUNGER: {text(e)}"
        elif k == "cow_line" and e.get("where", "born") in ("", "born"):
            letters.setdefault((k, "", True), []).append(f"{e.get('what')}({e.get('n')}){y}")
            continue
        elif k in ("barley", "stone_set", "song_sung", "cart_broken") and not first:
            continue
        elif k in ("letter", "money", "news_of_death") and not rare:
            letters.setdefault((k, O, first), []).append(y[:4])
            continue
        elif k == "fell_ill":
            s = f"ill {e.get('what')}"
        elif k == "called_up":
            s = "called up"
        elif k == "tree_planted":
            s = f"{e.get('what')} planted for them by {O}" if first and others else f"planted {e.get('what')} for {O}" if others else f"{e.get('what')} planted"
        elif k in ("house_built", "split"):
            s = f"{k} " + (text(e) if rare else "") + (f" h{e.get('house')}" if k == "house_built" else "")
        elif k == "stone_moved":
            s = f"MOVED STONE {e.get('n'):+} cm" if e.get("n") else "MOVED STONE"
        elif k == "cow_line":
            s = f"cow {e.get('what')} ({e.get('n')}th) {e.get('where', 'born')}"
        elif k == "wonder":
            s = f"saw first: {e.get('what')}"
        elif k == "peddler":
            s = f"bought {e.get('what')} from peddler"
        elif k == "married_out" and not first:
            continue
        else:
            s = ("SECRET " if e.get("secret") else "") + text(e)
        if s:
            row.append(f"{y}[{years(p['born'], e['day'])}] {s}")
    for (k, O, first), ys in letters.items():
        ys = [y[2:] if n and y[:4].isdigit() else y for n, y in enumerate(ys)]
        row.append({"letter": "letters to" if first else "letters from", "money": "sent money to" if first else "money from", "news_of_death": "their death told to" if first else "news of death of",
                    "help": "gave to" if first else "helped by", "hunger": "HUNGRY", "cow_line": "cows born"}[k] + f" {O} {','.join(ys)}".rstrip())
    if i in stone and not any("MOVED STONE" in r for r in row):
        row.append("stone " + ", ".join(f"{d(a).year}:{cm:+}" for a, cm in stone[i]))
    if row:
        out.append(" | ".join(row))
    return "\n".join(out)


if __name__ == "__main__":
    a = sys.argv[1:]
    ids = [int(x) for x in a[:-1]] if a[-1] == "=" else range(int(a[0]), min(int(a[1]), len(people)))
    print("\n".join(told(i) for i in ids))
