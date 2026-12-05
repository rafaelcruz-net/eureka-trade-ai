package com.memetrade.realexecution;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.botwallet.application.RealKillSwitchService;
import com.memetrade.botwallet.application.ReleaseService;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.Role;
import com.memetrade.realexecution.infra.LiquidationService;
import com.memetrade.realexecution.infra.RealModeService;
import com.memetrade.testsupport.SyntheticIds;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * 261201-bot-delete-discovery U4, Step 5, written BEFORE the code (rules.md BR3.2; security-design.md SD-3 "Cancelamentos";
 * NFR3.6): with one sale {@code CLOSE_REQUEST} and one order {@code BOT} of the same person PROPOSED, each path that
 * cancels unsent orders decides explicitly: the kill switch (when it is switched on and in its job of every minute) and
 * the revocation of the release spare the close request; the "vender tudo e sacar" cancels it with
 * {@code LIQUIDATION}; lowering the mode cancels it with {@code MODE_LOWERED}.
 */
class CloseRequestCancellationIT extends AbstractRealExecutionIT {

    @Autowired
    private RealKillSwitchService killSwitch;

    @Autowired
    private ReleaseService releases;

    @Autowired
    private LiquidationService liquidation;

    @Autowired
    private RealModeService modes;

    /** The person with a stopped bot and its close sale PROPOSED, and another bot with a BOT order PROPOSED. */
    private record Orders(Setup setup, UUID closeSale, UUID botOrder) {
        Principal person() {
            return new Principal(setup.tenantId(), setup.userId(), Role.BETA_USER);
        }
    }

    private Orders orders() {
        Setup setup = realBot("AUTO_FULL");
        jdbc.sql("update bot set state = 'STOPPED' where bot_id = :b")
                .param("b", setup.botId())
                .update();
        UUID otherBot = realBotRow(setup.tenantId(), setup.userId());
        UUID closeSale = CloseRequestRows.order(
                jdbc, setup, setup.botId(), "CLOSE_REQUEST", UUID.randomUUID(), SyntheticIds.mint(), "PROPOSED");
        UUID botOrder = CloseRequestRows.order(jdbc, setup, otherBot, "BOT", null, SyntheticIds.mint(), "PROPOSED");
        return new Orders(setup, closeSale, botOrder);
    }

    private String outcome(UUID order) {
        return jdbc.sql("select state || coalesce(':' || failure_code, '') from real_order where real_order_id = :id")
                .param("id", order)
                .query(String.class)
                .single();
    }

    @Test
    void theKillSwitchCancelsTheOrderOfTheBotAndSparesTheCloseRequest() {
        Orders orders = orders();
        UUID admin = UUID.randomUUID();
        transactions.execute(status -> killSwitch.activate(admin, "incidente no RPC"));
        try {
            killSwitch.cancelUnsentWhileActive();
            // The job of every minute runs again while the switch is on: the close sale is still spared.
            killSwitch.cancelUnsentWhileActive();

            assertThat(outcome(orders.botOrder())).isEqualTo("CANCELLED:KILL_SWITCH");
            assertThat(outcome(orders.closeSale())).isEqualTo("PROPOSED");
        } finally {
            transactions.execute(status -> killSwitch.deactivate(admin, "RPC normalizado"));
        }
    }

    @Test
    void theRevocationOfTheReleaseSparesTheCloseRequest() {
        Orders orders = orders();

        transactions.execute(
                status -> releases.revoke(UUID.randomUUID(), orders.setup().userId(), "revisão"));

        assertThat(outcome(orders.botOrder())).isEqualTo("CANCELLED:REAL_DISABLED");
        assertThat(outcome(orders.closeSale())).isEqualTo("PROPOSED");
    }

    @Test
    void theLiquidationCancelsBothWithLiquidation() {
        Orders orders = orders();

        liquidation.start(orders.person());

        assertThat(outcome(orders.botOrder())).isEqualTo("CANCELLED:LIQUIDATION");
        assertThat(outcome(orders.closeSale())).isEqualTo("CANCELLED:LIQUIDATION");
    }

    @Test
    void loweringTheModeCancelsBothWithModeLowered() {
        Orders orders = orders();

        modes.change(orders.person(), "SIGNED", null, null);

        assertThat(outcome(orders.botOrder())).isEqualTo("CANCELLED:MODE_LOWERED");
        assertThat(outcome(orders.closeSale())).isEqualTo("CANCELLED:MODE_LOWERED");
    }
}
