package com.memetrade.identity.infra;

import java.util.List;
import java.util.Locale;
import org.springframework.boot.actuate.endpoint.SanitizableData;
import org.springframework.boot.actuate.endpoint.SanitizingFunction;

/**
 * The management page always hides the three keys of the registration, by property and by variable, whatever
 * {@code show-values} says (261229-cadastro-usuario SD-4), like the key of the audit references.
 */
public class RegistrationKeySanitizer implements SanitizingFunction {

    /** The names without separators: {@code request-digest-hmac-key}, {@code cpf-key} and {@code cpf-hmac-key}. */
    private static final List<String> NAMES = List.of("requestdigesthmackey", "cpfkey", "cpfhmackey");

    @Override
    public SanitizableData apply(SanitizableData data) {
        if (data.getKey() == null) {
            return data;
        }
        String name = data.getKey().toLowerCase(Locale.ROOT).replaceAll("[._-]", "");
        return NAMES.stream().anyMatch(name::endsWith) ? data.withValue(SanitizableData.SANITIZED_VALUE) : data;
    }
}
