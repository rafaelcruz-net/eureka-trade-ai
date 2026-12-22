package com.memetrade.identity.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.domain.legal.LegalVersion;
import com.memetrade.identity.infra.LegalCatalogReader.LoadedVersion;
import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/**
 * 261221-site-comercial U3, Step 11 (US6.1): the terms the REAL requires and the version marked current in the real
 * catalog change together. If only one of them moved to a new version, the REAL would accept an old text, or refuse
 * everyone who accepted the one in force.
 */
@Tag("u2-legal-texts")
class RequiredTermsVersionTest {

    private static final String REQUIRED = "memetrade.real.required-terms-version";

    @Test
    void theVersionTheRealRequiresIsTheOneMarkedCurrentInTheCatalog() throws IOException {
        List<String> marked =
                LegalCatalogReader.read(new PathMatchingResourcePatternResolver(), "classpath:terms/").stream()
                        .map(LoadedVersion::legal)
                        .filter(LegalVersion::markedCurrent)
                        .map(LegalVersion::version)
                        .toList();

        assertThat(marked).as("the versions marked current").hasSize(1);
        assertThat(required()).as(REQUIRED).isEqualTo(marked);
    }

    /** Every value of the shipped configuration, whatever the profile. */
    private static List<String> required() throws IOException {
        List<PropertySource<?>> documents =
                new YamlPropertySourceLoader().load("application", new ClassPathResource("application.yml"));
        return documents.stream()
                .filter(document -> document.containsProperty(REQUIRED))
                .map(document -> String.valueOf(document.getProperty(REQUIRED)))
                .toList();
    }
}
