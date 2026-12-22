package com.memetrade.shared.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.marketdata.infra.PriceHistoryProperties;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

/**
 * 261211-canvas-charts U2, Step 6 (NFR1.12, reliability-design.md): the api checks the {@code statement_timeout} of the
 * trend query at start-up, 1 s to 5 s, with a message that names the property; the shipped default is 2 s.
 */
class RuntimeSettingsGuardTrendReadTimeoutTest {

    private static MockEnvironment api(String timeout) {
        MockEnvironment environment = new MockEnvironment()
                .withProperty(RuntimeSettingsGuard.POOL_PROPERTY, "20")
                .withProperty(RuntimeSettingsGuard.SCHEDULER_PROPERTY, "25");
        if (timeout != null) {
            environment.withProperty(RuntimeSettingsGuard.TREND_READ_TIMEOUT_PROPERTY, timeout);
        }
        return environment;
    }

    @Test
    void theDefaultTheEdgesAndAnAbsentValueAreAccepted() {
        for (String accepted : new String[] {"2s", "PT2S", "1s", "5s", "1500ms"}) {
            assertThatCode(() -> new RuntimeSettingsGuard(api(accepted)))
                    .as(accepted)
                    .doesNotThrowAnyException();
        }
        assertThatCode(() -> new RuntimeSettingsGuard(api(null))).doesNotThrowAnyException();
    }

    @Test
    void belowOneSecondIsRefusedNamingTheProperty() {
        assertThatThrownBy(() -> new RuntimeSettingsGuard(api("999ms")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("memetrade.marketdata.trend-read-timeout");
    }

    @Test
    void aboveFiveSecondsIsRefusedNamingTheProperty() {
        assertThatThrownBy(() -> new RuntimeSettingsGuard(api("PT6S")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("memetrade.marketdata.trend-read-timeout");
    }

    @Test
    void somethingThatIsNotADurationIsRefused() {
        assertThatThrownBy(() -> new RuntimeSettingsGuard(api("two seconds")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("memetrade.marketdata.trend-read-timeout");
    }

    @Test
    void theWorkerDoesNotCheckTheTimeoutItNeverUses() {
        MockEnvironment worker = new MockEnvironment()
                .withProperty(ProcessRole.PROPERTY, "worker")
                .withProperty(RuntimeSettingsGuard.POOL_PROPERTY, "40")
                .withProperty(RuntimeSettingsGuard.SCHEDULER_PROPERTY, "32")
                .withProperty(RuntimeSettingsGuard.TREND_READ_TIMEOUT_PROPERTY, "1ms");

        assertThatCode(() -> new RuntimeSettingsGuard(worker)).doesNotThrowAnyException();
    }

    @Test
    void thePropertiesDefaultToTwoSecondsAndRefuseOutOfRange() {
        assertThat(PriceHistoryProperties.defaults().trendReadTimeout()).isEqualTo(Duration.ofSeconds(2));
        assertThatThrownBy(() -> new PriceHistoryProperties(Duration.ofMillis(999)))
                .hasMessageContaining("memetrade.marketdata.trend-read-timeout");
        assertThatThrownBy(() -> new PriceHistoryProperties(Duration.ofSeconds(6)))
                .hasMessageContaining("memetrade.marketdata.trend-read-timeout");
    }
}
