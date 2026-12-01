package com.memetrade.identity.domain.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** 261201-mainnet-beta-launch U1 (SP-07): CIDR ranges of the trusted proxies, NFR3.1 and NFR3.3. */
@Tag("u1")
class InternalNetworksTest {

    @Test
    void anIpv4RangeContainsOnlyItsOwnAddresses() {
        InternalNetworks networks = InternalNetworks.parse("TRUSTED_PROXIES", List.of("10.40.0.0/24"));

        assertThat(networks.contains("10.40.0.17")).isTrue();
        assertThat(networks.contains("10.40.0.0")).isTrue();
        assertThat(networks.contains("10.40.0.255")).isTrue();
        assertThat(networks.contains("10.40.1.17")).isFalse();
        assertThat(networks.contains("203.0.113.7")).isFalse();
    }

    @Test
    void anIpv6RangeContainsOnlyItsOwnAddresses() {
        InternalNetworks networks = InternalNetworks.parse("TRUSTED_PROXIES", List.of("fd00::/8"));

        assertThat(networks.contains("fd00::1")).isTrue();
        assertThat(networks.contains("fdff:1::2")).isTrue();
        assertThat(networks.contains("2001:db8::1")).isFalse();
        assertThat(networks.contains("10.40.0.17")).isFalse();
    }

    @Test
    void aBareAddressIsASingleHostAndEntriesAreStripped() {
        InternalNetworks networks = InternalNetworks.parse("TRUSTED_PROXIES", List.of(" 10.40.4.9 "));

        assertThat(networks.contains("10.40.4.9")).isTrue();
        assertThat(networks.contains("10.40.4.10")).isFalse();
    }

    @Test
    void aHostNameIsRefusedAndNeverResolved() {
        assertThatThrownBy(() -> InternalNetworks.parse("TRUSTED_PROXIES", List.of("localhost")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("TRUSTED_PROXIES has an entry that is not a CIDR of IP literals: localhost");
        assertThat(InternalNetworks.parse("TRUSTED_PROXIES", List.of("0.0.0.0/0"))
                        .contains("example.test"))
                .isFalse();
    }

    @Test
    void anInvalidEntryNamesTheGivenSetting() {
        for (String invalid : List.of("10.40.0.0/33", "10.40.0.0/-1", "fd00::/129", "10.40.0.0/24/1", "10.40.0.0/")) {
            assertThatThrownBy(() -> InternalNetworks.parse("TRUSTED_PROXIES", List.of(invalid)))
                    .as(invalid)
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageStartingWith("TRUSTED_PROXIES has an entry")
                    .hasMessageEndingWith(invalid)
                    .hasMessageNotContaining("MEMETRADE_LEGAL_RATE_LIMIT_INTERNAL_NETWORKS");
        }
    }

    @Test
    void theLegalDocumentsOverloadKeepsItsOwnSettingName() {
        assertThatThrownBy(() -> InternalNetworks.parse(List.of("10.0.0.0/33")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageStartingWith(InternalNetworks.LEGAL_INTERNAL_NETWORKS_SETTING)
                .hasMessageNotContaining("TRUSTED_PROXIES");
    }

    @Test
    void anEmptyListTrustsNothing() {
        InternalNetworks networks = InternalNetworks.parse("TRUSTED_PROXIES", List.of());

        assertThat(networks.isEmpty()).isTrue();
        assertThat(networks.contains("10.40.0.17")).isFalse();
    }
}
