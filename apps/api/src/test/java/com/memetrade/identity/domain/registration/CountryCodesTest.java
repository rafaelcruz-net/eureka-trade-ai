package com.memetrade.identity.domain.registration;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 261229-cadastro-usuario U1, Step 5, written before the code (BR1.4): one list of countries for the api and the app. */
class CountryCodesTest {

    @Test
    void hasTheOfficialCodesOfIso3166() {
        assertThat(CountryCodes.all()).hasSize(249).allMatch(code -> code.matches("[A-Z]{2}"));
        assertThat(CountryCodes.contains("BR")).isTrue();
        assertThat(CountryCodes.contains("PT")).isTrue();
    }

    @Test
    void refusesAnotherCaseReservedCodesAndAnythingElse() {
        assertThat(CountryCodes.contains("br")).isFalse();
        assertThat(CountryCodes.contains(" BR")).isFalse();
        assertThat(CountryCodes.contains("BRA")).isFalse();
        assertThat(CountryCodes.contains("XX")).isFalse();
        // Reserved, never assigned: the United Kingdom is GB.
        assertThat(CountryCodes.contains("UK")).isFalse();
        assertThat(CountryCodes.contains("")).isFalse();
        assertThat(CountryCodes.contains(null)).isFalse();
    }

    /** The list of the app is a file of the repository; the two have exactly the same codes. */
    @Test
    void theListOfTheAppHasTheSameCodes() throws Exception {
        JsonNode countries = new ObjectMapper()
                .readTree(Path.of("..", "web", "src", "features", "registration", "countries.json")
                        .toFile());
        List<String> codes = new ArrayList<>();
        for (JsonNode country : countries) {
            codes.add(country.path("code").asText());
            assertThat(country.path("name").asText()).isNotBlank();
        }
        assertThat(codes).doesNotHaveDuplicates().containsExactlyInAnyOrderElementsOf(CountryCodes.all());
    }
}
