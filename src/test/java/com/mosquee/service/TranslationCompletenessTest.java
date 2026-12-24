package com.mosquee.service;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class TranslationCompletenessTest {

    @Test
    void frenchAndArabicShouldHaveEveryEnglishKey() throws IOException {
        for (String language : new String[] {"fr", "ar"}) {
            Set<String> missing = new HashSet<>(keys("en"));
            missing.removeAll(keys(language));
            assertEquals(Set.of(), missing, language);
        }
    }

    private Set<String> keys(String language) throws IOException {
        Properties properties = new Properties();
        try (var reader = new InputStreamReader(getClass().getResourceAsStream(
                "/i18n/messages_" + language + ".properties"), StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        return properties.stringPropertyNames();
    }
}
