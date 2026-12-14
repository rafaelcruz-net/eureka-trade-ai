package com.memetrade.scanner.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.marketdata.api.MarketListingQuery.Filters;
import com.memetrade.marketdata.api.MarketListingQuery.Position;
import com.memetrade.marketdata.api.MarketListingQuery.SortField;
import com.memetrade.marketdata.api.MarketListingQuery.SortOrder;
import com.memetrade.marketdata.api.MarketListingQuery.TokenSearch;
import com.memetrade.shared.error.ApiException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** The opaque cursor of the list (BR2.6, BR2.7). */
@Tag("u1")
class ScannerCursorTest {

    private static final ScannerQuery QUERY =
            new ScannerQuery(Filters.none(), SortField.LIQUIDITY, SortOrder.DESC, Optional.empty(), 50);
    private static final ScannerCursor CURSOR = new ScannerCursor(
            Instant.parse("2026-10-28T12:00:00Z"),
            QUERY.filtersDigest(),
            SortField.LIQUIDITY,
            SortOrder.DESC,
            new Position(Optional.of(new BigDecimal("1234.50")), "MintA", "solana"),
            50);

    @Test
    void roundTripsPhotoFiltersOrderPositionAndOffset() {
        assertThat(ScannerCursor.decode(CURSOR.encode())).isEqualTo(CURSOR);
        ScannerCursor unknownLast = new ScannerCursor(
                CURSOR.snapshotAt(), "d", SortField.AGE, SortOrder.ASC, new Position(Optional.empty(), "m", "c"), 0);
        assertThat(ScannerCursor.decode(unknownLast.encode())).isEqualTo(unknownLast);
    }

    @Test
    void theCursorIsOpaqueUrlSafeText() {
        assertThat(CURSOR.encode()).matches("[A-Za-z0-9_-]+");
    }

    @Test
    void malformedOrTamperedCursorsAreValidationFailed() {
        String json = "{\"v\":1,\"s\":\"x\"}";
        for (String bad : new String[] {
            "not base64 !", "e30", Base64.getUrlEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8))
        }) {
            assertThatThrownBy(() -> ScannerCursor.decode(bad))
                    .isInstanceOfSatisfying(ApiException.class, refused -> assertThat(
                                    refused.fields().getFirst().field())
                            .isEqualTo("cursor"));
        }
    }

    @Test
    void aNegativeOffsetIsRefused() {
        String encoded =
                new ScannerCursor(CURSOR.snapshotAt(), "d", SortField.AGE, SortOrder.ASC, CURSOR.last(), -1).encode();

        assertThatThrownBy(() -> ScannerCursor.decode(encoded)).isInstanceOf(ApiException.class);
    }

    // 261213-canvas-fidelity U2 (BR1.6, NFR8.4, NFR8.6): the search is part of the key of the cursor.

    private static final String TEST_MINT = "TestMintSearch" + "1".repeat(30);

    private static ScannerQuery searching(Optional<TokenSearch> search, Filters filters) {
        return new ScannerQuery(filters, SortField.LIQUIDITY, SortOrder.DESC, Optional.empty(), 50, search);
    }

    private static Optional<TokenSearch> prefix(String term) {
        return Optional.of(new TokenSearch(term, Optional.empty()));
    }

    private static Optional<TokenSearch> mint(String term) {
        return Optional.of(new TokenSearch(term, Optional.of(term)));
    }

    @Test
    void withoutSearchTheDigestIsTheOneOfTodayByteForByte() {
        assertThat(QUERY.filtersDigest()).isEqualTo("140e4f1628954bce");
        assertThat(searching(Optional.empty(), Filters.none()).filtersDigest()).isEqualTo("140e4f1628954bce");
    }

    @Test
    void theSamePrefixInAnotherCaseGivesTheSameDigest() {
        assertThat(searching(prefix("bonk"), Filters.none()).filtersDigest())
                .isEqualTo(searching(prefix("BONK"), Filters.none()).filtersDigest())
                .isNotEqualTo(QUERY.filtersDigest());
    }

    @Test
    void theSameMintInAnotherCaseGivesAnotherDigestAndItsCursorIsRefused() {
        String swapped = "tESTmINTsEARCH" + "1".repeat(30);
        ScannerQuery upper = searching(mint(TEST_MINT), Filters.none());
        ScannerQuery lower = searching(mint(swapped), Filters.none());
        ScannerCursor ofUpper = new ScannerCursor(
                CURSOR.snapshotAt(), upper.filtersDigest(), SortField.LIQUIDITY, SortOrder.DESC, CURSOR.last(), 50);

        assertThat(upper.filtersDigest()).isNotEqualTo(lower.filtersDigest());
        assertThat(ofUpper.requireFor(upper)).isEqualTo(ofUpper);
        assertThatThrownBy(() -> ofUpper.requireFor(lower)).isInstanceOf(ApiException.class);
    }

    @Test
    void theSameSearchWithAndWithoutAFilterGivesDifferentDigests() {
        Filters minLiquidity = new Filters(
                Optional.of(new BigDecimal("1000")),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty());

        assertThat(searching(prefix("bo"), Filters.none()).filtersDigest())
                .isNotEqualTo(searching(prefix("bo"), minLiquidity).filtersDigest());
    }

    @Test
    void aCursorWithoutSearchIsRefusedInASearchAndTheOtherWayAround() {
        ScannerQuery search = searching(prefix("bo"), Filters.none());
        ScannerCursor ofSearch = new ScannerCursor(
                CURSOR.snapshotAt(), search.filtersDigest(), SortField.LIQUIDITY, SortOrder.DESC, CURSOR.last(), 50);

        assertThatThrownBy(() -> CURSOR.requireFor(search)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> ofSearch.requireFor(QUERY)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> ofSearch.requireFor(searching(prefix("bon"), Filters.none())))
                .as("a cursor of another search")
                .isInstanceOf(ApiException.class);
        assertThat(ofSearch.requireFor(searching(prefix("BO"), Filters.none())))
                .as("the next page of the same search")
                .isEqualTo(ofSearch);
    }

    @Test
    @Tag("u4")
    void aCursorContinuesOnlyTheSameQuery() {
        assertThat(CURSOR.requireFor(QUERY)).isEqualTo(CURSOR);
        assertThatThrownBy(() -> CURSOR.requireFor(
                        new ScannerQuery(Filters.none(), SortField.LIQUIDITY, SortOrder.ASC, Optional.empty(), 50)))
                .isInstanceOf(ApiException.class);
    }
}
