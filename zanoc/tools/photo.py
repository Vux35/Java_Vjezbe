#!/usr/bin/env python3
"""Stands the village against the church wall on 1 July 1908, half past nine in the evening, the way the photographer did it.

Four rows: children on the ground, the old ones and the mothers with babies on benches, women and half-grown ones
standing, and the men behind them on a plank. Households keep together, more or less, because nobody can prevent it.
Writes world/photo.json: one record per person {id, row, place, lap}, places counted from the left.
"""
import json
import os

HERE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
people = json.load(open(f"{HERE}/world/people.json"))
events = json.load(open(f"{HERE}/world/events.json"))
photo = next(e for e in events if e["kind"] == "photograph")
day = photo["day"]
age = lambda i: (day - people[i]["born"]) / 365.25
home = lambda i: [h for a, h in people[i]["at"] if a <= day][-1]
here = photo["who"]
babies = [i for i in here if age(i) < 3]
laps = {}
for b in babies:
    m = people[b].get("mother")
    laps[b] = m if m in here else min((i for i in here if home(i) == home(b) and age(i) > 30), key=age)
holding = set(laps.values())
rows = [[], [], [], []]
for i in here:
    if i in laps:
        continue
    a, man = age(i), people[i]["sex"] == "m"
    rows[0 if a < 13.6 else 1 if a >= 47 or i in holding else 3 if man and a >= 18.5 else 2].append(i)
# The households from left to right, the way they came up the path.
order = [16, 17, 26, 3, 25, 33, 34, 7, 29, 4, 10, 30, 20, 2, 22, 15, 24, 31, 28, 12, 32]
rank = {h: k for k, h in enumerate(order)}
for r in rows:
    r.sort(key=lambda i: (rank[home(i)], -age(i) if r is rows[0] else people[i]["born"]))
# The priest in the middle of the bench, the teacher at the right-hand end where he could see everybody.
def put(i, r, k):
    for row in rows:
        if i in row:
            row.remove(i)
    rows[r].insert(k, i)
put(488, 1, len(rows[1]) // 2)
put(481, 3, len(rows[3]))
put(338, 1, 0)      # Lazar at the very end, nearest to the way home, because of the lamp
out = []
for r, row in enumerate(rows):
    for k, i in enumerate(row):
        out.append({"id": i, "row": r + 1, "place": k + 1})
for b, m in laps.items():
    q = next(o for o in out if o["id"] == m)
    out.append({"id": b, "row": q["row"], "place": q["place"], "lap": m})
with open(f"{HERE}/world/photo.json", "w") as f:
    f.write("[\n" + ",\n".join(json.dumps(o) for o in sorted(out, key=lambda o: (o["row"], o["place"], "lap" in o))) + "\n]\n")
if __name__ == "__main__":
    for r, row in enumerate(rows):
        print("ROW", r + 1, len(row))
        print("  ", " ".join(f"{k+1}:{people[i]['name']}#{i}({age(i):.0f})" for k, i in enumerate(row)))
    print("LAPS", " ".join(f"{people[b]['name']}#{b} on {people[m]['name']}#{m}" for b, m in laps.items()))
