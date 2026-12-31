package com.memetrade.marketdata.api;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Optional;

/**
 * 261229-cadastro-usuario U4 (entities.md Position; SD-6): a quantity of a token as exact decimal text, never a float
 * nor scientific notation.
 */
public final class TokenQuantity {

    /** The decimals of a mint are one unsigned byte. */
    private static final int MAX_DECIMALS = 255;

    private TokenQuantity() {}

    public static String text(BigDecimal quantity) {
        return quantity.signum() == 0 ? "0" : quantity.stripTrailingZeros().toPlainString();
    }

    /** Base units with the decimals of the token; empty when the decimals are unknown or not a valid number. */
    public static Optional<String> text(BigInteger baseUnits, MarketValue decimals) {
        if (!(decimals instanceof MarketValue.Known known)
                || known.value().stripTrailingZeros().scale() > 0
                || known.value().signum() < 0
                || known.value().compareTo(BigDecimal.valueOf(MAX_DECIMALS)) > 0) {
            return Optional.empty();
        }
        return Optional.of(text(new BigDecimal(baseUnits, known.value().intValueExact())));
    }
}
