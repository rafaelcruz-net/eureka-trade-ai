package com.memetrade.identity.infra;

import com.memetrade.identity.api.InviteStatus;
import com.memetrade.identity.domain.invite.Invite;
import com.memetrade.identity.domain.invite.InviteCursor;
import com.memetrade.identity.domain.invite.InviteRepository;
import com.memetrade.identity.domain.invite.InviteStorageException;
import com.memetrade.shared.email.EmailAddress;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.IntSupplier;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.support.TransactionTemplate;

/** Invitations in PostgreSQL with parameterised SQL; row locks by {@code SELECT … FOR UPDATE} (NFR4.2, NFR4.4). */
@Repository
public class JdbcInviteRepository implements InviteRepository {

    private static final String COLUMNS = """
            invite_id, tenant_id, code_digest, code_suffix, status, issued_by, created_at, expires_at, used_at,
            used_by_user_id, revoked_at, email
            """;

    private static final int PURGE_TIMEOUT_SECONDS = 5;

    private final JdbcClient jdbc;
    private final TransactionTemplate purges;

    public JdbcInviteRepository(JdbcClient jdbc, PlatformTransactionManager transactionManager) {
        this.jdbc = jdbc;
        this.purges = new TransactionTemplate(transactionManager);
        this.purges.setTimeout(PURGE_TIMEOUT_SECONDS);
    }

    @Override
    public void insert(Invite invite) {
        write(() -> jdbc.sql("""
                        insert into invite (invite_id, tenant_id, code_digest, code_suffix, status, issued_by,
                                            created_at, expires_at, email)
                        values (:id, :tenant, :digest, :suffix, :status, :issuedBy, :created, :expires, :email)
                        """)
                .param("id", invite.inviteId())
                .param("tenant", invite.tenantId())
                .param("digest", invite.codeDigest())
                .param("suffix", invite.codeSuffix())
                .param("status", invite.storedStatus().name())
                .param("issuedBy", invite.issuedBy())
                .param("created", Timestamp.from(invite.createdAt()))
                .param("expires", Timestamp.from(invite.expiresAt()))
                .param("email", invite.email().map(EmailAddress::value).orElse(null))
                .update());
    }

    @Override
    public Optional<Invite> findByDigest(String codeDigest) {
        return jdbc.sql("select " + COLUMNS + " from invite where code_digest = :digest")
                .param("digest", codeDigest)
                .query(JdbcInviteRepository::map)
                .optional();
    }

    @Override
    public Optional<Invite> findById(UUID inviteId) {
        return jdbc.sql("select " + COLUMNS + " from invite where invite_id = :id")
                .param("id", inviteId)
                .query(JdbcInviteRepository::map)
                .optional();
    }

    @Override
    public Optional<Invite> findByDigestForUpdate(String codeDigest) {
        return jdbc.sql("select " + COLUMNS + " from invite where code_digest = :digest for update")
                .param("digest", codeDigest)
                .query(JdbcInviteRepository::map)
                .optional();
    }

    @Override
    public Optional<Invite> findByIdForUpdate(UUID inviteId) {
        return jdbc.sql("select " + COLUMNS + " from invite where invite_id = :id for update")
                .param("id", inviteId)
                .query(JdbcInviteRepository::map)
                .optional();
    }

    /** The use also erases the e-mail, which has no purpose any more (261229-cadastro-usuario BR4.7). */
    @Override
    public boolean markUsed(UUID inviteId, UUID userId, Instant usedAt) {
        return write(() -> jdbc.sql("""
                        update invite set status = 'USED', used_at = :at, used_by_user_id = :user, email = null
                        where invite_id = :id and status = 'PENDING'
                        """)
                        .param("at", Timestamp.from(usedAt))
                        .param("user", userId)
                        .param("id", inviteId)
                        .update())
                == 1;
    }

    @Override
    public void eraseEmailUsedBy(UUID tenantId, UUID userId) {
        write(() ->
                jdbc.sql("""
                        update invite set email = null
                        where used_by_user_id = :user and tenant_id = :tenant and email is not null
                        """).param("user", userId).param("tenant", tenantId).update());
    }

    /** The revocation also erases the e-mail, in the same command (261229-cadastro-usuario U2 BR3.1). */
    @Override
    public boolean markRevoked(UUID inviteId, Instant revokedAt) {
        return write(() -> jdbc.sql("""
                        update invite set status = 'REVOKED', revoked_at = :at, email = null
                        where invite_id = :id and status = 'PENDING'
                        """)
                        .param("at", Timestamp.from(revokedAt))
                        .param("id", inviteId)
                        .update())
                == 1;
    }

    /**
     * One batch of the purge, in a transaction of its own. The whole table is read: it is small, and the partial index
     * of the rows with an e-mail waits for more than 10,000 invitations (ED-1).
     */
    @Override
    public int eraseEmailOfClosedInvites(Instant now, int limit) {
        try {
            return purges.execute(status -> jdbc.sql("""
                            update invite set email = null
                            where invite_id in (
                                select invite_id from invite
                                where email is not null and (status <> 'PENDING' or expires_at < :now)
                                order by expires_at, invite_id
                                limit :limit
                                for update skip locked)
                            """)
                    .param("now", Timestamp.from(now))
                    .param("limit", limit)
                    .update());
        } catch (DataAccessException | TransactionException failure) {
            throw new InviteStorageException(sqlState(failure));
        }
    }

    /**
     * SD-5: a database that refuses a write quotes the row in its message, with the e-mail in it; it leaves here only as
     * its SQLState. One that is down or slow goes on as today, because its message has no value of the row and the
     * route answers {@code 503}.
     */
    private static int write(IntSupplier command) {
        try {
            return command.getAsInt();
        } catch (DataAccessResourceFailureException | TransientDataAccessException unavailable) {
            throw unavailable;
        } catch (DataAccessException refused) {
            throw new InviteStorageException(sqlState(refused));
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

    @Override
    public List<Invite> page(Optional<InviteCursor> after, int limit) {
        if (after.isEmpty()) {
            return jdbc.sql("select " + COLUMNS + " from invite order by created_at desc, invite_id limit :limit")
                    .param("limit", limit)
                    .query(JdbcInviteRepository::map)
                    .list();
        }
        return jdbc.sql("select " + COLUMNS + """
                         from invite
                        where created_at < :created or (created_at = :created and invite_id > :id)
                        order by created_at desc, invite_id
                        limit :limit
                        """)
                .param("created", Timestamp.from(after.get().createdAt()))
                .param("id", after.get().inviteId())
                .param("limit", limit)
                .query(JdbcInviteRepository::map)
                .list();
    }

    @Override
    public Map<InviteStatus, Long> countByStatusAt(Instant now) {
        Map<InviteStatus, Long> counts = new EnumMap<>(InviteStatus.class);
        jdbc.sql("""
                        select case when status = 'PENDING' and expires_at < :now then 'EXPIRED' else status end as state,
                               count(*) as total
                        from invite
                        group by 1
                        """)
                .param("now", Timestamp.from(now))
                .query((rs, n) -> Map.entry(InviteStatus.valueOf(rs.getString("state")), rs.getLong("total")))
                .list()
                .forEach(entry -> counts.put(entry.getKey(), entry.getValue()));
        return counts;
    }

    private static Invite map(ResultSet rs, int row) throws SQLException {
        return new Invite(
                rs.getObject("invite_id", UUID.class),
                rs.getObject("tenant_id", UUID.class),
                rs.getString("code_digest"),
                rs.getString("code_suffix"),
                InviteStatus.valueOf(rs.getString("status")),
                rs.getString("issued_by"),
                instant(rs, "created_at"),
                instant(rs, "expires_at"),
                instant(rs, "used_at"),
                rs.getObject("used_by_user_id", UUID.class),
                instant(rs, "revoked_at"),
                email(rs));
    }

    private static Optional<EmailAddress> email(ResultSet rs) throws SQLException {
        String stored = rs.getString("email");
        if (stored == null) {
            return Optional.empty();
        }
        Optional<EmailAddress> email = EmailAddress.parse(stored);
        if (email.isEmpty()) {
            // Read as "no e-mail" it would only refuse the person without a trace of why.
            throw new IllegalStateException("The stored e-mail of an invitation is not a valid address");
        }
        return email;
    }

    private static Instant instant(ResultSet rs, String column) throws SQLException {
        Timestamp value = rs.getTimestamp(column);
        return value == null ? null : value.toInstant();
    }
}
