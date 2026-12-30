package com.memetrade.testsupport;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.memetrade.identity.domain.registration.RegistrationInput;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Registrations of invented people for the tests (261229-cadastro-usuario, BR8.2): the name says it is a test, the
 * e-mail is of a domain reserved for examples and the CPF comes only from {@link TestCpfs}.
 */
public final class TestRegistrations {

    /** The e-mail of every test invitation that names no other, and of the registrations below. */
    public static final String EMAIL = "convite@example.test";

    public static final String FULL_NAME = "Pessoa de Teste";
    public static final String BIRTH_DATE = "1990-05-17";

    private TestRegistrations() {}

    /** Someone who lives in Brazil, with the CPF number {@code n}. */
    public static RegistrationInput brazil(int n) {
        return new RegistrationInput(FULL_NAME, EMAIL, "BR", BIRTH_DATE, TestCpfs.number(n));
    }

    /** Someone who lives in Portugal, without a CPF; as many accounts as a test needs. */
    public static RegistrationInput portugal() {
        return new RegistrationInput(FULL_NAME, EMAIL, "PT", BIRTH_DATE, null);
    }

    /** The body of the check and the field {@code registration} of the creation; an absent value is left out. */
    public static ObjectNode json(ObjectMapper mapper, RegistrationInput input) {
        ObjectNode body = mapper.createObjectNode();
        put(body, "fullName", input.fullName());
        put(body, "email", input.email());
        put(body, "country", input.country());
        put(body, "birthDate", input.birthDate());
        put(body, "cpf", input.cpf());
        return body;
    }

    private static void put(ObjectNode body, String field, String value) {
        if (value != null) {
            body.put(field, value);
        }
    }

    /** The registration of someone in Portugal for an account created by SQL; nothing when it already has one. */
    public static void insert(JdbcClient jdbc, UUID tenantId, UUID userId) {
        jdbc.sql("""
                        insert into user_registration
                            (user_id, tenant_id, full_name, email, country, birth_date, created_at, updated_at)
                        values (:user, :tenant, :name, :email, 'PT', cast(:birth as date), :now, :now)
                        on conflict (user_id) do nothing
                        """)
                .param("user", userId)
                .param("tenant", tenantId)
                .param("name", FULL_NAME)
                .param("email", EMAIL)
                .param("birth", BIRTH_DATE)
                .param("now", Timestamp.from(Instant.parse("2026-01-01T00:00:00Z")))
                .update();
    }
}
