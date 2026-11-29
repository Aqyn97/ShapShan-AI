package kz.shapshan.search;

import static kz.shapshan.search.SearchRequest.Mode.*;

import static org.assertj.core.api.Assertions.*;

import kz.shapshan.shared.ApiFailure;

import org.junit.jupiter.api.Test;

class SearchRequestTest {
    @Test
    void normalizesUnicodeAndWhitespaceForCacheKeys() {
        assertThat(new SearchRequest(TITLE, "  Café   世界 ", " A  B ", 1, 20))
                .isEqualTo(new SearchRequest(TITLE, "Café 世界", "A B", 1, 20));
    }

    @Test
    void isbn10And13ShareCacheIdentity() {
        assertThat(new SearchRequest(ISBN, "0306406152", null, 1, 20))
                .isEqualTo(new SearchRequest(ISBN, "9780306406157", "", 1, 20));
    }

    @Test
    void validatesBoundaries() {
        for (String value : new String[] {"", "  ", "x".repeat(201), "a\u0000b"})
            assertThatThrownBy(() -> new SearchRequest(TITLE, value, null, 1, 20))
                    .isInstanceOf(ApiFailure.class);
        assertThatThrownBy(() -> new SearchRequest(TITLE, "a", null, 0, 20))
                .isInstanceOf(ApiFailure.class);
        assertThatThrownBy(() -> new SearchRequest(TITLE, "a", null, 1, 41))
                .isInstanceOf(ApiFailure.class);
        assertThatThrownBy(() -> new SearchRequest(AUTHOR, "a", "b", 1, 20))
                .isInstanceOf(ApiFailure.class);
        assertThatThrownBy(() -> new SearchRequest(TITLE, "a", null, 101, 20))
                .isInstanceOf(ApiFailure.class);
    }

    @Test
    void rejectsUrlIdentities() {
        assertThatThrownBy(
                        () ->
                                kz.shapshan.integrations.OpenLibrary.requireId(
                                        "https://evil.test/OL1W", 'W'))
                .isInstanceOf(ApiFailure.class);
    }
}
