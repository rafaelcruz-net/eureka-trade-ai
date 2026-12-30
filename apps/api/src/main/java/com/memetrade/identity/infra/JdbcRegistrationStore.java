package com.memetrade.identity.infra;

import com.memetrade.identity.domain.registration.CheckedRegistration;
import com.memetrade.identity.domain.registration.ProtectedCpf;
import com.memetrade.identity.domain.registration.RegistrationStorageException;
import com.memetrade.identity.domain.registration.RegistrationStore;
import com.memetrade.identity.domain.registration.StoredRegistration;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * {@link RegistrationStore} on {@code user_registration} with parameterised SQL (261229-cadastro-usuario ED-1, RD-1,
 * RD-2). There is no read before the write: the unique index on the mark of the CPF decides, and a conflict is zero rows,
 * never an error of the database.
 */
@Repository
public class JdbcRegistrationStore implements RegistrationStore {

    static final String FIND = """
            select user_id, tenant_id, full_name, email, country, birth_date, cpf_encrypted, cpf_key_version,
                   cpf_fingerprint, version, created_at, updated_at
            from user_registration
            where user_id = :user and tenant_id = :tenant
            """;

    private final JdbcClient jdbc;

    public JdbcRegistrationStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean insert(
            UUID tenantId, UUID accountId, CheckedRegistration registration, Optional<ProtectedCpf> cpf, Instant now) {
        return hidingThePerson(() -> jdbc.sql("""
                                insert into user_registration (user_id, tenant_id, full_name, email, country, birth_date,
                                                               cpf_encrypted, cpf_key_version, cpf_fingerprint,
                                                               created_at, updated_at)
                                values (:user, :tenant, :name, :email, :country, :birthDate, :encrypted, :keyVersion,
                                        :fingerprint, :now, :now)
                                on conflict do nothing
                                """)
                        .param("user", accountId)
                        .param("tenant", tenantId)
                        .param("name", registration.fullName())
                        .param("email", registration.email().value())
                        .param("country", registration.country())
                        .param("birthDate", registration.birthDate())
                        .param("encrypted", cpf.map(ProtectedCpf::encrypted).orElse(null), Types.BINARY)
                        .param("keyVersion", cpf.map(ProtectedCpf::keyVersion).orElse(null), Types.INTEGER)
                        .param("fingerprint", cpf.map(ProtectedCpf::fingerprint).orElse(null), Types.VARCHAR)
                        .param("now", Timestamp.from(now))
                        .update()
                == 1);
    }

    @Override
    public Optional<StoredRegistration> find(UUID tenantId, UUID accountId) {
        return hidingThePerson(() -> jdbc.sql(FIND)
                .param("user", accountId)
                .param("tenant", tenantId)
                .query(JdbcRegistrationStore::map)
                .optional());
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void erase(UUID tenantId, UUID accountId) {
        hidingThePerson(() -> jdbc.sql("delete from user_registration where user_id = :user and tenant_id = :tenant")
                .param("user", accountId)
                .param("tenant", tenantId)
                .update());
    }

    private static StoredRegistration map(ResultSet rs, int row) throws SQLException {
        byte[] encrypted = rs.getBytes("cpf_encrypted");
        Optional<ProtectedCpf> cpf = encrypted == null
                ? Optional.empty()
                : Optional.of(
                        new ProtectedCpf(encrypted, rs.getInt("cpf_key_version"), rs.getString("cpf_fingerprint")));
        return new StoredRegistration(
                rs.getObject("user_id", UUID.class),
                rs.getObject("tenant_id", UUID.class),
                rs.getString("full_name"),
                rs.getString("email"),
                rs.getString("country"),
                rs.getObject("birth_date", LocalDate.class),
                cpf,
                rs.getInt("version"),
                rs.getTimestamp("created_at").toInstant(),
                rs.getTimestamp("updated_at").toInstant());
    }

    /** SD-6: a failure of the database leaves here only as its SQLState, with neither its message nor its cause. */
    private static <T> T hidingThePerson(Supplier<T> command) {
        try {
            return command.get();
        } catch (DataAccessException failure) {
            throw new RegistrationStorageException(sqlState(failure));
        }
    }

    private static String sqlState(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException database && database.getSQLState() != null) {
                return database.getSQLState();
            }
        }
        return null;
    }
}
