package kz.shapshan.search;

import kz.shapshan.shared.ApiFailure;

import java.util.Locale;

public final class Isbn {
    private Isbn() {}

    public static String normalize(String value) {
        String s = value.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
        if (s.matches("[0-9]{9}[0-9X]")) {
            int sum = 0;
            for (int i = 0; i < 10; i++)
                sum += (10 - i) * (s.charAt(i) == 'X' ? 10 : s.charAt(i) - '0');
            if (sum % 11 == 0) return s;
        }
        if (s.matches("97[89][0-9]{10}")) {
            int sum = 0;
            for (int i = 0; i < 13; i++) sum += (s.charAt(i) - '0') * (i % 2 == 0 ? 1 : 3);
            if (sum % 10 == 0) return s;
        }
        throw new ApiFailure(400, "Enter a valid ISBN-10 or ISBN-13, including its checksum.");
    }

    public static String isbn13(String value) {
        String s = normalize(value);
        if (s.length() == 13) return s;
        String prefix = "978" + s.substring(0, 9);
        int sum = 0;
        for (int i = 0; i < 12; i++) sum += (prefix.charAt(i) - '0') * (i % 2 == 0 ? 1 : 3);
        return prefix + ((10 - sum % 10) % 10);
    }
}
