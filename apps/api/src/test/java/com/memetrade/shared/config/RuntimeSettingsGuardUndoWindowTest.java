package com.memetrade.shared.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.bots.infra.BotProperties;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

/**
 * 261201-bot-delete-discovery U2, Step 1 (NFR10.4, RD-3): the api checks the window of the undo of a bot deletion at
 * start-up, 10 s to 30 s, with a message that names the property; the shipped default is 15 s.
 */
class RuntimeSettingsGuardUndoWindowTest {

    private static MockEnvironment api(String window) {
        MockEnvironment environment = new MockEnvironment()
                .withProperty(RuntimeSettingsGuard.POOL_PROPERTY, "20")
                .withProperty(RuntimeSettingsGuard.SCHEDULER_PROPERTY, "23");
        if (window != null) {
            environment.withProperty(RuntimeSettingsGuard.UNDO_WINDOW_PROPERTY, window);
        }
        return environment;
    }

    @Test
    void theDefaultAndTheEdgesOfTheRangeAreAccepted() {
        for (String accepted : new String[] {"PT15S", "15s", "10s", "PT30S"}) {
            assertThatCode(() -> new RuntimeSettingsGuard(api(accepted)))
                    .as(accepted)
                    .doesNotThrowAnyException();
        }
        assertThatCode(() -> new RuntimeSettingsGuard(api(null))).doesNotThrowAnyException();
    }

    @Test
    void nineSecondsAreRefusedNamingTheProperty() {
        assertThatThrownBy(() -> new RuntimeSettingsGuard(api("9s")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("memetrade.bots.deletion.undo-window");
    }

    @Test
    void thirtyOneSecondsAreRefusedNamingTheProperty() {
        assertThatThrownBy(() -> new RuntimeSettingsGuard(api("PT31S")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("memetrade.bots.deletion.undo-window");
    }

    @Test
    void somethingThatIsNotADurationIsRefused() {
        assertThatThrownBy(() -> new RuntimeSettingsGuard(api("fifteen")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("memetrade.bots.deletion.undo-window");
    }

    @Test
    void theWorkerDoesNotCheckTheWindowItNeverUses() {
        MockEnvironment worker = new MockEnvironment()
                .withProperty(ProcessRole.PROPERTY, "worker")
                .withProperty(RuntimeSettingsGuard.POOL_PROPERTY, "39")
                .withProperty(RuntimeSettingsGuard.SCHEDULER_PROPERTY, "31")
                .withProperty(RuntimeSettingsGuard.UNDO_WINDOW_PROPERTY, "1s");

        assertThatCode(() -> new RuntimeSettingsGuard(worker)).doesNotThrowAnyException();
    }

    @Test
    void thePropertiesDefaultToFifteenSecondsAndRefuseOutOfRange() {
        assertThat(new BotProperties.Deletion(null).undoWindow()).isEqualTo(Duration.ofSeconds(15));
        assertThatThrownBy(() -> new BotProperties.Deletion(Duration.ofSeconds(9)))
                .hasMessageContaining("memetrade.bots.deletion.undo-window");
        assertThatThrownBy(() -> new BotProperties.Deletion(Duration.ofSeconds(31)))
                .hasMessageContaining("memetrade.bots.deletion.undo-window");
    }
}
