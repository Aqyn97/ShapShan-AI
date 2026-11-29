package kz.shapshan.search;

import kz.shapshan.shared.ApiFailure;

import java.text.Normalizer;

public record SearchRequest(Mode mode, String q, String author, int page, int size) {
    public enum Mode {
        TITLE,
        AUTHOR,
        ISBN
    }

    public SearchRequest {
        if (mode == null
                || q == null
                || q.length() > 200
                || (author != null && author.length() > 200)) invalid();
        q = clean(q);
        author = author == null ? "" : clean(author);
        if (q.isBlank() || page < 1 || page > 100 || size < 1 || size > 40) invalid();
        if (mode != Mode.TITLE && !author.isBlank()) invalid();
        if (mode == Mode.ISBN) q = Isbn.isbn13(q);
    }

    private static String clean(String s) {
        if (s.codePoints().anyMatch(c -> Character.isISOControl(c) && !Character.isWhitespace(c)))
            invalid();
        return Normalizer.normalize(s, Normalizer.Form.NFC).strip().replaceAll("\\s+", " ");
    }

    private static void invalid() {
        throw new ApiFailure(400, "Search requires 1–200 characters, page 1–100 and size 1–40.");
    }
}
