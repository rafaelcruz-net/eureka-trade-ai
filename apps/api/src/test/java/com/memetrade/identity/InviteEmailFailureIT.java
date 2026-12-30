package com.memetrade.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.identity.domain.invite.InviteRepository;
import com.memetrade.testsupport.AbstractU3IT;
import com.memetrade.testsupport.AdminSessions;
import com.memetrade.testsupport.TestInvites;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 261229-cadastro-usuario U2, Step 7 (NFR2.6, NFR4.3): the database fails while an invitation with an e-mail is issued.
 * PostgreSQL quotes the refused row in its message, so neither the answer nor the log may repeat it.
 */
@ExtendWith(OutputCaptureExtension.class)
class InviteEmailFailureIT extends AbstractU3IT {

    private static final String EMAIL = "recusada-pelo-banco@example.test";
    private static final String CONSTRAINT = "invite_email_failure_it";

    @MockitoSpyBean
    private InviteRepository invites;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private AdminSessions adminSessions;

    private AdminSessions.AdminSession admin;
    private UUID tenant;

    @BeforeEach
    void anAdministratorAndATenant() {
        admin = adminSessions.openAdminSession();
        tenant = TestInvites.tenant(jdbc, "ACTIVE");
    }

    @AfterEach
    void restore() {
        reset(invites);
    }

    @Test
    void aRowTheDatabaseRefusesIs500WithoutTheEmailInTheAnswerOrInTheLog(CapturedOutput output) throws Exception {
        connect(OWNER)
                .sql("alter table invite add constraint " + CONSTRAINT + " check (email <> '" + EMAIL + "') not valid")
                .update();
        MockHttpServletResponse response;
        try {
            response = issue();
        } finally {
            connect(OWNER)
                    .sql("alter table invite drop constraint " + CONSTRAINT)
                    .update();
        }

        assertThat(response.getStatus()).isEqualTo(500);
        assertThat(response.getContentAsString()).doesNotContain(EMAIL, CONSTRAINT);
        // The handler logs the type of an unexpected failure only.
        assertThat(output.getAll()).contains("Unexpected error: ").doesNotContain(EMAIL);
        assertNothingWritten();
    }

    @Test
    void aDatabaseThatIsDownIs503AndTheKeyIsFree() throws Exception {
        doThrow(new DataAccessResourceFailureException("injected"))
                .when(invites)
                .insert(any());

        MockHttpServletResponse response = issue();

        assertThat(response.getStatus()).isEqualTo(503);
        assertThat(response.getContentAsString()).doesNotContain(EMAIL, "injected");
        assertNothingWritten();
    }

    private void assertNothingWritten() {
        assertThat(jdbc.sql("select count(*) from invite where tenant_id = :tenant")
                        .param("tenant", tenant)
                        .query(Long.class)
                        .single())
                .isZero();
        assertThat(jdbc.sql("select count(*) from idempotency_record where idempotency_key = :key")
                        .param("key", key)
                        .query(Long.class)
                        .single())
                .isZero();
    }

    private final UUID key = UUID.randomUUID();

    private MockHttpServletResponse issue() throws Exception {
        return mvc.perform(post("/api/v1/admin/invites")
                        .header("Authorization", admin.bearer())
                        .header("Idempotency-Key", key.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "tenantId",
                                tenant.toString(),
                                "expiresAt",
                                clock.instant().plus(Duration.ofDays(1)).toString(),
                                "email",
                                EMAIL))))
                .andReturn()
                .getResponse();
    }
}
