package com.ilyu2.kinetica;

import java.util.*;
import java.util.regex.*;

// reads the lyrics reply and tidies song names, no game code in here
final class LyricText {
    record Line(long at, String text) { }       // at is in milliseconds

    private static final Pattern STAMP = Pattern.compile("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?\\]");

    // turns "[01:02.50] words" lines into a sorted list
    static List<Line> lines(String lrc) {
        List<Line> out = new ArrayList<>();
        for (String row : lrc.split("\n")) {
            Matcher m = STAMP.matcher(row);
            List<Long> times = new ArrayList<>();
            int end = 0;
            while (m.find() && m.start() == end) {
                String part = m.group(3) == null ? "0" : (m.group(3) + "00").substring(0, 3);
                times.add(Long.parseLong(m.group(1)) * 60000 + Long.parseLong(m.group(2)) * 1000 + Long.parseLong(part));
                end = m.end();
            }
            for (long at : times) out.add(new Line(at, row.substring(end).trim()));
        }
        out.sort(Comparator.comparingLong(Line::at));
        return out;
    }

    // picks the timed lyrics whose length is closest to your song, or null
    static String pick(String json, double seconds) {
        String best = null;
        double closest = 5;          // more than this off is probably another version
        Object root = new Json(json).value();
        if (!(root instanceof List<?> list)) return null;
        for (Object o : list) {
            if (!(o instanceof Map<?, ?> song) || !(song.get("syncedLyrics") instanceof String lrc) || lrc.isBlank()) continue;
            double off = song.get("duration") instanceof Double d ? Math.abs(d - seconds) : 4.9;
            if (off < closest) { closest = off; best = lrc; }
        }
        return best;
    }

    // browser tabs add junk like (Official Video), returns {artist, title}
    static String[] clean(String artist, String title) {
        String t = title.replaceAll("(?i)\\s*[(\\[][^)\\]]*(official|video|audio|lyric|visuali[sz]er|remaster|\\bhd\\b|\\b4k\\b)[^)\\]]*[)\\]]", "").trim();
        String a = artist.replaceAll("(?i)\\s*-\\s*topic$|\\s*vevo$", "").trim();
        int dash = t.indexOf(" - ");
        if (dash > 0 && (a.isEmpty() || t.substring(0, dash).toLowerCase(Locale.ROOT).contains(a.toLowerCase(Locale.ROOT)))) {
            a = t.substring(0, dash).trim();
            t = t.substring(dash + 3).trim();
        }
        return new String[] {a, t};
    }

    // just enough JSON to read the reply
    private static final class Json {
        private final String s; private int i;
        Json(String s) { this.s = s; }
        Object value() {
            try { return next(); } catch (RuntimeException broken) { return null; }
        }
        private Object next() {
            char c = skip();
            if (c == '[') {
                i++; List<Object> list = new ArrayList<>();
                while (skip() != ']') list.add(next());
                i++; return list;
            }
            if (c == '{') {
                i++; Map<String, Object> map = new HashMap<>();
                while (skip() != '}') { String key = (String) next(); map.put(key, next()); }
                i++; return map;
            }
            if (c == '"') return string();
            int from = i;
            while (i < s.length() && ",]} \n\r\t".indexOf(s.charAt(i)) < 0) i++;
            String word = s.substring(from, i);
            if (word.equals("null")) return null;
            if (word.equals("true") || word.equals("false")) return Boolean.valueOf(word);
            return Double.valueOf(word);
        }
        private char skip() {
            while (" ,:\n\r\t".indexOf(s.charAt(i)) >= 0) i++;
            return s.charAt(i);
        }
        private String string() {
            StringBuilder out = new StringBuilder();
            for (i++; s.charAt(i) != '"'; i++) {
                char c = s.charAt(i);
                if (c != '\\') { out.append(c); continue; }
                char e = s.charAt(++i);
                if (e == 'n') out.append('\n');
                else if (e == 't') out.append(' ');
                else if (e == 'u') { out.append((char) Integer.parseInt(s.substring(i + 1, i + 5), 16)); i += 4; }
                else if (e != 'r' && e != 'b' && e != 'f') out.append(e);
            }
            i++;
            return out.toString();
        }
    }
}
