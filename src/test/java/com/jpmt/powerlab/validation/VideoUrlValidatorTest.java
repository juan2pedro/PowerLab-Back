package com.jpmt.powerlab.validation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class VideoUrlValidatorTest {

    private final VideoUrlValidator validator = new VideoUrlValidator();

    private boolean valid(String value) {
        return validator.isValid(value, null);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void acceptsNullOrBlankBecauseFieldIsOptional(String value) {
        assertThat(valid(value)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "https://youtu.be/jbuUKTgmUoY",
            "https://www.youtube.com/watch?v=XXY78-Qx5w0",
            "https://www.youtube.com/shorts/xaQ-SIdpT5E",
            "https://m.youtube.com/watch?v=abc",
            "https://drive.google.com/file/d/123/preview",
            "https://www.instagram.com/reel/abc/",
            "https://www.tiktok.com/@user/video/123"
    })
    void acceptsHttpsLinksFromAllowedHosts(String value) {
        assertThat(valid(value)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "http://youtu.be/jbuUKTgmUoY",            // no https
            "https://vimeo.com/123456",               // host no permitido
            "https://youtube.com.evil.com/watch?v=x", // sufijo enganoso
            "ftp://drive.google.com/file",            // esquema invalido
            "not a url",                              // sin host
            "youtube.com/watch?v=x"                   // sin esquema
    })
    void rejectsNonHttpsOrDisallowedHosts(String value) {
        assertThat(valid(value)).isFalse();
    }

    @Test
    void rejectsLinksLongerThanTheColumn() {
        String tooLong = "https://www.youtube.com/watch?v=" + "a".repeat(500);
        assertThat(valid(tooLong)).isFalse();
    }
}
