package kz.shapshan.search;

import static org.assertj.core.api.Assertions.*;

import kz.shapshan.shared.ApiFailure;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

class IsbnTest {
    @ParameterizedTest
    @ValueSource(strings = {"0-306-40615-2", " 0306406152 ", "9780306406157"})
    void normalizesEquivalentEditions(String value) {
        assertThat(Isbn.isbn13(value)).isEqualTo("9780306406157");
    }

    @Test
    void supportsXChecksum() {
        assertThat(Isbn.normalize("0-8044-2957-x")).isEqualTo("080442957X");
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "9780306406158",
                "0306406153",
                "123",
                "abcdefghij",
                "978030640615X",
                "0000000000000",
                "978-<script>",
                "X306406152"
            })
    void rejectsInvalidChecksums(String value) {
        assertThatThrownBy(() -> Isbn.normalize(value)).isInstanceOf(ApiFailure.class);
    }

    @Test
    void preservesIsbn13WithoutLoss() {
        assertThat(Isbn.isbn13("9791234567896")).isEqualTo("9791234567896");
    }
}
