package com.memetrade.waitlist.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * 261221-site-comercial U1, Step 10 (BR1.1, BR1.2; NFR4.7; SD-4): the function of the API over the table of cases that
 * the test of the site reads too.
 */
class EmailAddressTest {

    record Case(String name, String raw, Optional<String> normalized) {
        @Override
        public String toString() {
            return name;
        }
    }

    static List<Case> cases() throws IOException {
        try (InputStream table = EmailAddressTest.class.getResourceAsStream("/waitlist/email-cases.json")) {
            List<Case> cases = new ArrayList<>();
            for (JsonNode node : new ObjectMapper().readTree(table).path("cases")) {
                JsonNode repeated = node.path("prefix");
                String prefix = repeated.path("text")
                        .asText("")
                        .repeat(repeated.path("times").asInt(0));
                cases.add(new Case(
                        node.path("name").asText(),
                        prefix + node.path("input").asText(),
                        node.has("normalized")
                                ? Optional.of(prefix + node.path("normalized").asText())
                                : Optional.empty()));
            }
            return cases;
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void everyCaseOfTheSharedTable(Case example) {
        assertThat(EmailAddress.parse(example.raw()).map(EmailAddress::value)).isEqualTo(example.normalized());
    }

    @Test
    void theTableHasOneCaseForEachForbiddenCategoryAndTheLimits() throws IOException {
        assertThat(cases()).extracting(Case::name).anyMatch(name -> name.startsWith("Cc"));
        for (String category : List.of("Cc", "Cf", "Zs", "Zl", "Zp", "Cs", "Co", "Cn")) {
            assertThat(cases()).as(category).anySatisfy(example -> assertThat(example.name())
                    .startsWith(category + ","));
        }
        assertThat(cases())
                .filteredOn(example -> example.normalized().isPresent())
                .anySatisfy(example -> assertThat(example.raw()).hasSize(254));
        assertThat(cases())
                .filteredOn(example -> example.normalized().isEmpty())
                .anySatisfy(example -> assertThat(example.raw()).hasSize(254))
                .anySatisfy(example -> assertThat(example.raw()).hasSize(255));
    }

    @Test
    void aMissingTextIsRefusedAndEqualityIsByTheNormalisedValue() {
        assertThat(EmailAddress.parse(null)).isEmpty();
        assertThat(EmailAddress.parse(" A@Example.com ")).isEqualTo(EmailAddress.parse("a@example.com"));
        assertThat(EmailAddress.parse("a@example.com").orElseThrow())
                .hasSameHashCodeAs(EmailAddress.parse("A@example.com").orElseThrow())
                .isNotEqualTo("a@example.com");
    }
}
