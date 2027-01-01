package com.memetrade.identity.infra;

import com.memetrade.identity.api.AccountStanding.State;
import com.memetrade.identity.api.AdminAccess;
import com.memetrade.identity.api.Principal;
import com.memetrade.identity.api.Role;
import com.memetrade.identity.api.UserDirectory;
import com.memetrade.identity.api.UserDirectoryUnavailable;
import com.memetrade.identity.domain.registration.CpfMasker;
import com.memetrade.identity.domain.registration.ProtectedCpf;
import com.memetrade.identity.domain.registration.RegistrationChecks;
import com.memetrade.identity.domain.registration.RegistrationRefusal;
import com.memetrade.identity.domain.standing.AccountFacts;
import com.memetrade.identity.domain.standing.StandingRule;
import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * {@link UserDirectory} on PostgreSQL (261229-cadastro-usuario U6, SD-3, PD-1): one query for each page, which asks for
 * one row more to know whether there is another. {@link StandingRule} says the state of each row and the filter is in
 * the query; a test compares both in every combination.
 *
 * <p>With the registration off there is another query, which reads neither the registration nor the refusal: an
 * account not blocked is active, because the rule would call all of them pending (BR4.6). A block (U7, BR6.1) comes before
 * the rest in both, and its reason is never read.
 */
@Component
@ProcessRole(ProcessRole.Kind.API)
public class JdbcUserDirectory implements UserDirectory {

    /** Every guest account is created with its wallet, in one transaction. */
    private static final String WITH_THE_REGISTRATION = """
            select u.user_id, u.created_at, w.address, r.user_id is not null as registered, f.reason,
                   b.user_id is not null as blocked,
                   r.full_name, r.email, r.country, r.birth_date, r.cpf_encrypted, r.cpf_key_version, r.cpf_fingerprint
            from app_user u
            join wallet w on w.user_id = u.user_id
            left join user_registration r on r.user_id = u.user_id and r.tenant_id = u.tenant_id
            left join registration_refusal f on f.user_id = u.user_id and f.tenant_id = u.tenant_id
            left join account_block b on b.user_id = u.user_id and b.tenant_id = u.tenant_id
            where u.role = 'BETA_USER' and u.status = 'ACTIVE'
            """;

    private static final String THE_ACCOUNT_ONLY = """
            select u.user_id, u.created_at, w.address, b.user_id is not null as blocked
            from app_user u
            join wallet w on w.user_id = u.user_id
            left join account_block b on b.user_id = u.user_id and b.tenant_id = u.tenant_id
            where u.role = 'BETA_USER' and u.status = 'ACTIVE'
            """;

    private static final String BY_ANY_FIELD = """
             and (w.address = :term or r.full_name ilike :part escape '\\' or r.email ilike :part escape '\\')
            """;

    private static final String BY_THE_WALLET = " and w.address = :term\n";

    private static final String BLOCKED = " and b.user_id is not null\n";
    private static final String NOT_BLOCKED = " and b.user_id is null\n";

    private final JdbcClient jdbc;
    private final AdminAccess admins;
    private final CpfMasker masker;
    private final boolean registrationEnabled;
    private final Clock clock;

    public JdbcUserDirectory(
            JdbcClient jdbc, AdminAccess admins, CpfMasker masker, RegistrationProperties registration, Clock clock) {
        this.jdbc = jdbc;
        this.admins = admins;
        this.masker = masker;
        this.registrationEnabled = registration.enabled();
        this.clock = clock;
    }

    @Override
    public UserPage page(Query query, Principal administrator) {
        if (administrator == null || !admins.isAdministrator(administrator)) {
            throw new ApiException(ErrorCode.FORBIDDEN_ROLE, "Only an administrator can list the accounts.");
        }
        if (registrationEnabled) {
            return read(
                    WITH_THE_REGISTRATION
                            + query.state().map(JdbcUserDirectory::filter).orElse(""),
                    BY_ANY_FIELD,
                    query,
                    this::withTheRegistration);
        }
        String filter = "";
        if (query.state().isPresent()) {
            switch (query.state().get()) {
                case ACTIVE -> filter = NOT_BLOCKED;
                case BLOCKED -> filter = BLOCKED;
                case REGISTRATION_PENDING, REGISTRATION_REFUSED -> {
                    return new UserPage(List.of(), Optional.empty());
                }
            }
        }
        return read(THE_ACCOUNT_ONLY + filter, BY_THE_WALLET, query, JdbcUserDirectory::accountOnly);
    }

    /** {@link StandingRule} written for the query, over the guests in use only. */
    private static String filter(State state) {
        return switch (state) {
            case ACTIVE -> NOT_BLOCKED + " and r.user_id is not null\n";
            case REGISTRATION_PENDING -> NOT_BLOCKED + " and r.user_id is null and f.user_id is null\n";
            case REGISTRATION_REFUSED -> NOT_BLOCKED + " and r.user_id is null and f.user_id is not null\n";
            case BLOCKED -> BLOCKED;
        };
    }

    private UserPage read(String select, String byTheTerm, Query query, RowMapper<UserRow> mapper) {
        JdbcClient.StatementSpec statement = jdbc.sql(select
                        + (query.term().isPresent() ? byTheTerm : "")
                        + (query.after().isPresent() ? " and (u.created_at, u.user_id) < (:at, :id)\n" : "")
                        + " order by u.created_at desc, u.user_id desc limit :rows")
                .param("rows", query.limit() + 1);
        if (query.term().isPresent()) {
            statement = statement.param("term", query.term().get());
            if (registrationEnabled) {
                statement = statement.param("part", "%" + escaped(query.term().get()) + "%");
            }
        }
        if (query.after().isPresent()) {
            statement = statement
                    .param("at", Timestamp.from(query.after().get().createdAt()))
                    .param("id", query.after().get().userId());
        }
        try {
            return page(statement.query(mapper).list(), query.limit());
        } catch (DataAccessException failure) {
            throw new UserDirectoryUnavailable(sqlState(failure));
        }
    }

    private static UserPage page(List<UserRow> rows, int limit) {
        if (rows.size() <= limit) {
            return new UserPage(rows, Optional.empty());
        }
        List<UserRow> items = new ArrayList<>(rows.subList(0, limit));
        UserRow last = items.getLast();
        return new UserPage(items, Optional.of(new Position(last.createdAt(), last.userId())));
    }

    /** The signs of the pattern are common letters of a term (BR4.4). */
    private static String escaped(String term) {
        return term.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private UserRow withTheRegistration(ResultSet rs, int row) throws SQLException {
        boolean registered = rs.getBoolean("registered");
        State state = StandingRule.of(new AccountFacts(
                        Role.BETA_USER,
                        true,
                        rs.getBoolean("blocked"),
                        registered,
                        Optional.ofNullable(rs.getString("reason")).map(RegistrationRefusal::valueOf)))
                .state();
        UUID userId = rs.getObject("user_id", UUID.class);
        return new UserRow(
                userId,
                rs.getString("address"),
                rs.getTimestamp("created_at").toInstant(),
                state,
                registered ? Optional.of(person(userId, rs)) : Optional.empty());
    }

    private RegisteredPerson person(UUID userId, ResultSet rs) throws SQLException {
        byte[] encrypted = rs.getBytes("cpf_encrypted");
        Optional<String> cpf = encrypted == null
                ? Optional.empty()
                : Optional.of(masker.mask(
                        userId,
                        new ProtectedCpf(encrypted, rs.getInt("cpf_key_version"), rs.getString("cpf_fingerprint"))));
        return new RegisteredPerson(
                rs.getString("full_name"),
                rs.getString("email"),
                rs.getString("country"),
                RegistrationChecks.ageToday(rs.getObject("birth_date", LocalDate.class), clock),
                cpf);
    }

    private static UserRow accountOnly(ResultSet rs, int row) throws SQLException {
        return new UserRow(
                rs.getObject("user_id", UUID.class),
                rs.getString("address"),
                rs.getTimestamp("created_at").toInstant(),
                rs.getBoolean("blocked") ? State.BLOCKED : State.ACTIVE,
                Optional.empty());
    }

    private static String sqlState(DataAccessException failure) {
        return failure.getMostSpecificCause() instanceof SQLException database ? database.getSQLState() : null;
    }
}
