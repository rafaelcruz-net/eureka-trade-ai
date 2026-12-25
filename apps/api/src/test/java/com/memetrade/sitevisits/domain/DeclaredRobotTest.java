package com.memetrade.sitevisits.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** 261221-site-comercial U6, Step 4 (BR1.3): who counts as a robot that declares itself. */
class DeclaredRobotTest {

    private static final String PHONE = "Mozilla/5.0 (Linux; Android 14; %s) AppleWebKit/537.36 Chrome/140.0 Safari";

    @ParameterizedTest
    @ValueSource(
            strings = {
                "Mozilla/5.0 (compatible; Googlebot/2.1; +http://www.google.com/bot.html)",
                "Mozilla/5.0 (compatible; bingbot/2.0)",
                "Screaming Crawler",
                "Baiduspider/2.0",
                "Mozilla/5.0 (compatible; Yahoo! Slurp)",
                "Mozilla/5.0 HeadlessChrome/140.0",
                "Mozilla/5.0 Chrome-Lighthouse",
                "facebookexternalhit/1.1",
                "Mozilla/5.0 (compatible; Google-InspectionTool/1.0)",
                "Mediapartners-Google"
            })
    void everyMarkOfTheListIsARobot(String header) {
        assertThat(DeclaredRobot.declaredBy(header)).isTrue();
    }

    @Test
    void theCaseOfTheLettersDoesNotMatter() {
        assertThat(DeclaredRobot.declaredBy("GOOGLEBOT")).isTrue();
        assertThat(DeclaredRobot.declaredBy("hEaDlEsS")).isTrue();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/140.0.0.0",
                "Mozilla/5.0 (iPhone; CPU iPhone OS 18_0 like Mac OS X) AppleWebKit/605.1.15 Version/18.0 Safari",
                "Mozilla/5.0 (X11; Linux x86_64; rv:140.0) Gecko/20100101 Firefox/140.0"
            })
    void aCommonBrowserIsAVisit(String header) {
        assertThat(DeclaredRobot.declaredBy(header)).isFalse();
    }

    @ParameterizedTest
    @NullAndEmptySource
    void aCallWithoutTheHeaderIsAVisit(String header) {
        assertThat(DeclaredRobot.declaredBy(header)).isFalse();
    }

    @Test
    void thePhoneOfTheBrandCubotIsAVisit() {
        assertThat(DeclaredRobot.declaredBy(PHONE.formatted("CUBOT_X70"))).isFalse();
        assertThat(DeclaredRobot.declaredBy(PHONE.formatted("Cubot Note 50"))).isFalse();
    }

    @Test
    void aRobotOnAPhoneOfThatBrandIsStillARobot() {
        assertThat(DeclaredRobot.declaredBy(PHONE.formatted("CUBOT_X70") + " Googlebot/2.1"))
                .isTrue();
    }
}
