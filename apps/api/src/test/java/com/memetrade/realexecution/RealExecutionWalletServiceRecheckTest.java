package com.memetrade.realexecution;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.memetrade.botwallet.api.RealExecutionWallet;
import com.memetrade.botwallet.api.RealExecutionWallet.Recheck;
import com.memetrade.botwallet.api.RealExecutionWallet.RecheckReason;
import com.memetrade.botwallet.api.RealOperationMode;
import com.memetrade.botwallet.api.RealPauseReason;
import com.memetrade.botwallet.api.RealStateQuery;
import com.memetrade.botwallet.api.RealStateView;
import com.memetrade.botwallet.application.BotWalletService;
import com.memetrade.botwallet.application.RealExecutionWalletService;
import com.memetrade.botwallet.domain.BotWalletRepository;
import com.memetrade.botwallet.domain.TxSignerPort;
import com.memetrade.botwallet.infra.RealProperties;
import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * 261201-bot-delete-discovery U4, Step 3, written BEFORE the code (rules.md BR3.1; security-design.md SD-3; NFR3.6): the
 * recheck before signing and before sending takes the origin of the order. The kill switch cancels every origin but
 * {@code CLOSE_REQUEST}; a close request stops only on DIVERGENCE, RESTORE and RESTORE_CHECK_PENDING; the release is not
 * part of the recheck; the REAL off and a lowered mode still cancel it.
 */
class RealExecutionWalletServiceRecheckTest {

    private static final UUID TENANT = UUID.randomUUID();
    private static final UUID USER = UUID.randomUUID();

    private final RealStateQuery state = mock(RealStateQuery.class);

    private RealExecutionWalletService wallets(boolean realEnabled) {
        RealProperties properties = mock(RealProperties.class);
        when(properties.enabled()).thenReturn(realEnabled);
        return new RealExecutionWalletService(
                mock(BotWalletRepository.class),
                mock(TxSignerPort.class),
                mock(BotWalletService.class),
                properties,
                state);
    }

    private void state(Set<RealPauseReason> reasons, RealOperationMode mode, boolean released) {
        when(state.readRealState(TENANT, USER))
                .thenReturn(Optional.of(
                        new RealStateView(UUID.randomUUID(), true, released, mode, 1_000L, 10L, reasons, Map.of())));
    }

    private Recheck recheck(RealExecutionWallet.Origin origin) {
        return wallets(true).recheckBeforeSend(TENANT, USER, RealOperationMode.AUTO_FULL, origin);
    }

    @Test
    void theKillSwitchCancelsTheBotAndTheLiquidationButNotTheCloseRequest() {
        state(EnumSet.of(RealPauseReason.KILL_SWITCH), RealOperationMode.AUTO_FULL, true);

        assertThat(recheck(RealExecutionWallet.Origin.CLOSE_REQUEST)).isEqualTo(Recheck.allowed());
        assertThat(recheck(RealExecutionWallet.Origin.BOT)).isEqualTo(new Recheck.Cancelled(RecheckReason.KILL_SWITCH));
        assertThat(recheck(RealExecutionWallet.Origin.USER_LIQUIDATION))
                .isEqualTo(new Recheck.Cancelled(RecheckReason.KILL_SWITCH));
    }

    @ParameterizedTest
    @EnumSource(
            value = RealPauseReason.class,
            names = {"DIVERGENCE", "RESTORE", "RESTORE_CHECK_PENDING"})
    void aDivergenceOrTheRestoreCancelsTheCloseRequestAsPaused(RealPauseReason reason) {
        state(EnumSet.of(reason, RealPauseReason.KILL_SWITCH), RealOperationMode.AUTO_FULL, true);

        assertThat(recheck(RealExecutionWallet.Origin.CLOSE_REQUEST))
                .isEqualTo(new Recheck.Cancelled(RecheckReason.PAUSED));
    }

    @ParameterizedTest
    @EnumSource(
            value = RealPauseReason.class,
            names = {"USER", "DAILY_LOSS", "UPSTREAM", "ADMIN"})
    void theOtherPausesStopTheBotButNotTheCloseRequestNorTheLiquidation(RealPauseReason reason) {
        state(EnumSet.of(reason), RealOperationMode.AUTO_FULL, true);

        assertThat(recheck(RealExecutionWallet.Origin.CLOSE_REQUEST)).isEqualTo(Recheck.allowed());
        assertThat(recheck(RealExecutionWallet.Origin.USER_LIQUIDATION)).isEqualTo(Recheck.allowed());
        assertThat(recheck(RealExecutionWallet.Origin.BOT)).isEqualTo(new Recheck.Cancelled(RecheckReason.PAUSED));
    }

    @Test
    void withoutTheReleaseTheCloseRequestIsAllowed() {
        state(EnumSet.noneOf(RealPauseReason.class), RealOperationMode.AUTO_FULL, false);

        assertThat(recheck(RealExecutionWallet.Origin.CLOSE_REQUEST)).isEqualTo(Recheck.allowed());
    }

    @Test
    void theRealOffAndALoweredModeStillCancelTheCloseRequest() {
        state(EnumSet.of(RealPauseReason.KILL_SWITCH), RealOperationMode.SIGNED, true);

        assertThat(wallets(false)
                        .recheckBeforeSend(
                                TENANT, USER, RealOperationMode.AUTO_FULL, RealExecutionWallet.Origin.CLOSE_REQUEST))
                .isEqualTo(new Recheck.Cancelled(RecheckReason.REAL_DISABLED));
        assertThat(recheck(RealExecutionWallet.Origin.CLOSE_REQUEST))
                .isEqualTo(new Recheck.Cancelled(RecheckReason.MODE_LOWERED));
    }
}
