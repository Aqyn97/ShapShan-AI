package kz.shapshan.music;

import kz.shapshan.shared.ApiFailure;

import java.text.Normalizer;
import java.time.*;
import java.util.*;

public record MusicQuery(String title, String artist, int page, int size) {
    public MusicQuery {
        title = clean(title);
        artist = clean(artist);
        if (title.isEmpty() && artist.isEmpty())
            throw new ApiFailure(400, "Enter a song title or artist.");
        if (page < 1 || page > 100 || size < 1 || size > 20)
            throw new ApiFailure(400, "Music page must be 1–100 and size 1–20.");
    }

    private static String clean(String value) {
        String s =
                Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFC)
                        .strip()
                        .replaceAll("\\s+", " ");
        if (s.length() > 200 || s.codePoints().anyMatch(Character::isISOControl))
            throw new ApiFailure(400, "Music input must contain at most 200 readable characters.");
        return s;
    }

    public String lucene() {
        return (title.isEmpty() ? "" : "recording:" + quote(title))
                + (title.isEmpty() || artist.isEmpty() ? "" : " AND ")
                + (artist.isEmpty() ? "" : "artist:" + quote(artist));
    }

    private static String quote(String s) {
        StringBuilder b = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            if ("+-!(){}[]^\"~*?:\\/&|".indexOf(c) >= 0) b.append('\\');
            b.append(c);
        }
        return b.append('"').toString();
    }

    public static UUID mbid(String s) {
        if (s == null
                || !s.matches("(?i)[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"))
            throw new ApiFailure(400, "Use a complete MusicBrainz recording MBID.");
        return UUID.fromString(s);
    }

    public static String date(String s) {
        if (s == null || s.isEmpty()) return null;
        try {
            if (s.matches("[0-9]{4}")) Year.parse(s);
            else if (s.matches("[0-9]{4}-[0-9]{2}")) YearMonth.parse(s);
            else if (s.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) LocalDate.parse(s);
            else throw new IllegalArgumentException();
            return s;
        } catch (Exception ex) {
            throw new ApiFailure(502, "The music provider returned an invalid date.");
        }
    }
}
