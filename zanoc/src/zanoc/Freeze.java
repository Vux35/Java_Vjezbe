package zanoc;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Writes one village down for good, one record to a line. */
final class Freeze {
    private final Village v;
    private final Path dir;
    /** Old event number to new. */
    private int[] number;
    private final List<Event> kept = new ArrayList<>();

    private Freeze(Village v, Path dir) {
        this.v = v;
        this.dir = dir;
    }

    public static void main(String[] args) throws IOException {
        long seed = Long.parseLong(args[0]);
        Path dir = Path.of(args[1]);
        Files.createDirectories(dir);
        Terrain land = Terrain.load(Main.CACHE);
        Village v = new Village(seed, new Sites(land), new Climate()).run();
        List<String[]> faults = Check.faults(v);
        if (!faults.isEmpty()) throw new IllegalStateException("not fit to keep: " + String.join(" ", faults.get(0)));
        new Freeze(v, dir).write();
    }

    private void write() throws IOException {
        keep();
        events();
        people();
        houses();
        things();
        songs();
        weather();
        land();
        Main.report(v);
    }

    /** Drops what was too small to notice, unless something that mattered came of it. */
    private void keep() {
        BitSet need = new BitSet();
        for (int i = v.events.size() - 1; i >= 0; i--) {
            Event e = v.events.get(i);
            if (e.weight >= 2) need.set(i);
        }
        Map<Event, Integer> at = new HashMap<>();
        for (int i = 0; i < v.events.size(); i++) at.put(v.events.get(i), i);
        for (int i = v.events.size() - 1; i >= 0; i--) {
            if (need.get(i)) for (Event b : v.events.get(i).because) need.set(at.get(b));
        }
        number = new int[v.events.size()];
        java.util.Arrays.fill(number, -1);
        for (int i = 0; i < v.events.size(); i++) {
            if (!need.get(i)) continue;
            number[i] = kept.size();
            kept.add(v.events.get(i));
        }
        index = at;
    }

    private Map<Event, Integer> index;

    private int num(Event e) {
        return e == null ? -1 : number[index.get(e)];
    }

    private PrintStream open(String name) throws IOException {
        return new PrintStream(Files.newOutputStream(dir.resolve(name)), false, StandardCharsets.UTF_8);
    }

    private static void array(PrintStream p, List<String> lines) {
        p.println("[");
        for (int i = 0; i < lines.size(); i++) p.println(lines.get(i) + (i == lines.size() - 1 ? "" : ","));
        p.println("]");
        p.close();
    }

    /** A JSON object put together field by field; empty values are left out. */
    private static final class Row {
        private final StringBuilder s = new StringBuilder("{");

        Row put(String k, String x) {
            if (x == null || x.isEmpty()) return this;
            return raw(k, quote(x));
        }

        Row put(String k, long x) {
            return raw(k, Long.toString(x));
        }

        Row some(String k, long x, long unless) {
            return x == unless ? this : raw(k, Long.toString(x));
        }

        Row raw(String k, String json) {
            if (json.equals("[]")) return this;
            if (s.length() > 1) s.append(',');
            s.append('"').append(k).append("\":").append(json);
            return this;
        }

        String end() {
            return s.append('}').toString();
        }
    }

    static String quote(String x) {
        StringBuilder s = new StringBuilder("\"");
        for (char c : x.toCharArray()) {
            if (c == '"' || c == '\\') s.append('\\');
            s.append(c);
        }
        return s.append('"').toString();
    }

    private static String ints(List<int[]> rows) {
        StringBuilder s = new StringBuilder("[");
        for (int[] r : rows) {
            if (s.length() > 1) s.append(',');
            s.append('[');
            for (int i = 0; i < r.length; i++) s.append(i == 0 ? "" : ",").append(r[i]);
            s.append(']');
        }
        return s.append(']').toString();
    }

    private static String texts(Iterable<?> xs) {
        StringBuilder s = new StringBuilder("[");
        for (Object x : xs) {
            if (s.length() > 1) s.append(',');
            s.append(quote(x.toString().toLowerCase(Locale.ROOT).replace('_', ' ')));
        }
        return s.append(']').toString();
    }

    private void events() throws IOException {
        List<String> out = new ArrayList<>();
        for (Event e : kept) {
            StringBuilder who = new StringBuilder("["), why = new StringBuilder("[");
            for (Person p : e.who) who.append(who.length() > 1 ? "," : "").append(p.id);
            for (Event b : e.because) why.append(why.length() > 1 ? "," : "").append('[').append(num(b)).append(',').append(quote(Links.why(e, b))).append(']');
            out.add(new Row().put("id", num(e)).put("day", e.day).put("kind", e.kind.name().toLowerCase(Locale.ROOT)).put("w", e.weight)
                    .raw("who", who.append(']').toString()).raw("why", why.append(']').toString())
                    .some("house", e.house == null ? -1 : e.house.id, -1).some("spot", e.spot == null ? -1 : e.spot.id, -1)
                    .some("n", Math.round(e.amount * 10) / 10 == e.amount ? Math.round(e.amount) : Math.round(e.amount), 0)
                    .put("what", e.what).put("where", e.where)
                    .some("secret", e.secret ? 1 : 0, 0).put("text", Telling.tell(e)).end());
        }
        array(open("events.json"), out);
    }

    private void people() throws IOException {
        List<String> out = new ArrayList<>();
        Map<Person, Integer> song = new HashMap<>();
        for (Song s : v.songs) song.put(s.carrier, s.id);
        for (Person p : v.people) {
            Row r = new Row().put("id", p.id).put("name", p.name).put("clan", p.clan);
            String now = Telling.surname(p, p.dead() ? p.died : Cal.LAST);
            if (!now.equals(p.clan)) r.put("later", now);
            r.put("sex", p.man() ? "m" : "f").put("born", p.born).some("died", p.died, Person.NEVER);
            if (p.mother != null) r.put("mother", p.mother.id);
            if (p.father != null) r.put("father", p.father.id);
            if (p.sire != null && p.sire != p.father) r.put("sire", p.sire.id);
            if (p.nick.contains(":")) r.put(p.nick.substring(0, p.nick.indexOf(':')), Long.parseLong(p.nick.substring(p.nick.indexOf(':') + 1)));
            if (p.origin != null) r.put("from", Cal.year(p.born) > 1960 ? p.origin.replace("the mines in ", "") : p.origin);
            r.put("craft", p.craft).raw("marks", texts(p.marks)).put("cause", p.cause);
            if (p.godparent != null) r.put("godparent", p.godparent.id);
            if (p.goneForGood) r.put("gone", p.away);
            if (p.missing) r.put("missing", 1);
            StringBuilder u = new StringBuilder("[");
            for (Union w : p.unions) {
                u.append(u.length() > 1 ? "," : "").append('[').append(w.other(p).id).append(',').append(w.from).append(',').append(w.to == Person.NEVER ? -1 : w.to).append(']');
            }
            r.raw("wed", u.append(']').toString()).raw("at", ints(p.moves));
            r.put("eyes", p.genome.eyes()).put("hair", p.genome.hair());
            StringBuilder f = new StringBuilder(), t = new StringBuilder();
            for (Gene g : Genome.GENES) {
                if (g.discrete()) continue;
                // One character for each trait, from 0 to z, with the average in the middle.
                int k = (int) Math.max(0, Math.min(35, Math.round(17.5 + p.trait(g) * 6)));
                (g.face() ? f : t).append(Character.forDigit(k, 36));
            }
            r.put("face", f.toString()).put("temper", t.toString());
            if (song.containsKey(p)) r.put("song", song.get(p));
            out.add(r.end());
        }
        array(open("people.json"), out);
    }

    private void houses() throws IOException {
        List<String> out = new ArrayList<>();
        for (House h : v.houses) {
            Row r = new Row().put("id", h.id).raw("x", round(h.x)).raw("y", round(h.y)).put("name", h.name).put("built", h.built);
            StringBuilder s = new StringBuilder("[");
            for (int[] st : h.states) s.append(s.length() > 1 ? "," : "").append('[').append(st[0]).append(",\"").append(House.State.values()[st[1]].name().toLowerCase(Locale.ROOT)).append("\"]");
            r.raw("states", s.append(']').toString());
            if (h.dark != null) r.raw("dark", "[" + h.dark[0] + "," + h.dark[1] + "]");
            r.some("origin", num(h.origin), -1);
            out.add(r.end());
        }
        array(open("houses.json"), out);
        out.clear();
        for (Spot s : v.spots) {
            out.add(new Row().put("id", s.id).put("key", s.key).put("name", s.name).raw("x", round(s.x)).raw("y", round(s.y)).put("from", s.from).some("to", s.to, Person.NEVER)
                    .some("event", num(s.origin), -1).end());
        }
        array(open("places.json"), out);
        out.clear();
        for (Tree t : v.trees) {
            out.add(new Row().put("id", t.id).put("kind", t.species).raw("x", round(t.x)).raw("y", round(t.y)).put("planted", t.planted).some("ended", t.ended, Person.NEVER)
                    .put("for", t.forWhom.id).end());
        }
        array(open("trees.json"), out);
    }

    private static String round(double x) {
        return Double.toString(Math.round(x * 10) / 10.0);
    }

    private void things() throws IOException {
        List<String> out = new ArrayList<>();
        for (Thing t : v.things) {
            StringBuilder h = new StringBuilder("[");
            for (Event e : t.history) if (num(e) >= 0) h.append(h.length() > 1 ? "," : "").append(num(e));
            out.add(new Row().put("key", t.key).put("name", t.name).raw("keepers", ints(t.keepers)).raw("events", h.append(']').toString()).some("lost", t.lost ? 1 : 0, 0).end());
        }
        out.add(new Row().put("key", "stonelog").put("name", "where the stone stood").raw("log", ints(v.keepsakes.stoneLog)).end());
        array(open("things.json"), out);
        out.clear();
        for (Keepsakes.Cow c : v.keepsakes.cows) {
            Person p = c.event().who(0);
            out.add(new Row().put("n", c.number()).put("name", c.name()).put("born", c.born()).put("house", c.house()).some("who", p == null ? -1 : p.id, -1).some("event", num(c.event()), -1).end());
        }
        array(open("cows.json"), out);
    }

    private void songs() throws IOException {
        List<String> out = new ArrayList<>();
        Map<Song, Tune> tunes = Tune.all(v);
        for (Song s : v.songs) {
            Tune t = tunes.get(s);
            out.add(new Row().put("id", s.id).some("from", s.from == null ? -1 : s.from.id, -1).some("also", s.alsoFrom == null ? -1 : s.alsoFrom.id, -1)
                    .put("who", s.carrier.id).put("day", s.day).raw("verses", texts(s.verses)).raw("lost", texts(s.lost)).put("added", s.added)
                    .put("tune", t.letters()).raw("tempered", Double.toString(Math.round(t.tempered * 100) / 100.0)).put("pace", Math.round(t.pace)).end());
        }
        array(open("songs.json"), out);
    }

    /** Snow by the week, rain by the day, and a line for each year. */
    private void weather() throws IOException {
        List<String> out = new ArrayList<>();
        for (int y = 1726; y <= 2026; y++) {
            StringBuilder snow = new StringBuilder(), wet = new StringBuilder(), warm = new StringBuilder();
            int from = Cal.of(y, 1, 1), to = Cal.of(y + 1, 1, 1);
            for (int d = from; d < to; d++) {
                if ((d - from) % 5 == 0) {
                    snow.append(digit(v.sky.snow[d] / 10));
                    warm.append(digit((v.sky.temp[d] + 20) / 1.4));
                }
                wet.append(digit(v.sky.rain[d] <= 0.05 ? 0 : 1 + v.sky.rain[d] / 3));
            }
            out.add(new Row().put("year", y).put("snow", snow.toString()).put("temp", warm.toString()).put("rain", wet.toString())
                    .put("deepest", Math.round(v.sky.deepest[y - 1726])).put("harvest", Math.round(v.sky.harvestOf(y) * 100)).put("people", v.census[y - 1726]).end());
        }
        array(open("weather.json"), out);
    }

    private static char digit(double x) {
        return Character.forDigit((int) Math.max(0, Math.min(35, Math.round(x))), 36);
    }

    /** The valley as two pictures: heights in the first, water, snowslides and winter sun in the second. */
    private void land() throws IOException {
        int n = Terrain.N;
        Terrain t = v.land;
        byte[] a = new byte[n * n * 3], b = new byte[n * n * 3];
        for (int k = 0; k < n * n; k++) {
            int h = Math.round((t.height[k] - 800) * 60);
            a[k * 3] = (byte) (h >> 8);
            a[k * 3 + 1] = (byte) h;
            a[k * 3 + 2] = (byte) Math.min(255, Math.round(t.toWater[k] * 3));
            b[k * 3] = (byte) Math.min(255, Math.round(Math.log1p(t.flow[k]) * 18));
            b[k * 3 + 1] = (byte) Math.min(255, Math.round(t.avalanche[k] * 255));
            int half = (k / n / 2) * Terrain.M + (k % n) / 2;
            b[k * 3 + 2] = (byte) Math.min(255, Math.round(t.winterSun[half] * 32));
        }
        Png.rgb(dir.resolve("height.png"), n, n, a);
        Png.rgb(dir.resolve("land.png"), n, n, b);
    }
}
