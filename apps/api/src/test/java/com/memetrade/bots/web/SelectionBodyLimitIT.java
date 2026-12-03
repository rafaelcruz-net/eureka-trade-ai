package com.memetrade.bots.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * Step 16 of 261201-bot-delete-discovery U1 (security-design.md SD-3, NFR3.6): the byte limit of the selection and
 * draft bodies over real HTTP. A declared {@code Content-Length} above 16 KB is 413 without reading the body; a
 * {@code chunked} body of 20 KB without {@code Content-Length} is 413 with no write; a request without a session is 401
 * first; and the largest valid draft step stays below 4 KB, so the limit never refuses a real wizard.
 */
class SelectionBodyLimitIT extends AbstractSelectionRoutesIT {

    private static final int TWENTY_KB = 20 * 1024;

    @LocalServerPort
    private int port;

    private final HttpClient http =
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    @Test
    void aDeclaredLengthAboveTheLimitIs413AndNothingIsWritten() throws Exception {
        Guest guest = signIn();
        String botId = validated(guest, DISCOVERY);
        long version = version(botId);

        HttpResponse<String> response = send(
                guest.bearer(),
                "/api/v1/bots/" + botId + "/selection",
                HttpRequest.BodyPublishers.ofByteArray(padded(TWENTY_KB)));

        assertThat(response.statusCode()).isEqualTo(413);
        assertThat(json.readTree(response.body()).get("code").asText()).isEqualTo("PAYLOAD_TOO_LARGE");
        assertThat(version(botId)).isEqualTo(version);
    }

    @Test
    void aChunkedBodyAboveTheLimitIs413AndNothingIsWritten() throws Exception {
        Guest guest = signIn();
        String botId = validated(guest, DISCOVERY);
        long version = version(botId);
        String selection = storedSelection(botId);

        // ofInputStream has no known length: the client sends it with Transfer-Encoding: chunked.
        HttpResponse<String> selectionCall = send(
                guest.bearer(),
                "/api/v1/bots/" + botId + "/selection",
                HttpRequest.BodyPublishers.ofInputStream(() -> new ByteArrayInputStream(padded(TWENTY_KB))));
        HttpResponse<String> draftCall = send(
                guest.bearer(),
                "/api/v1/bots/" + botId + "/draft",
                HttpRequest.BodyPublishers.ofInputStream(() -> new ByteArrayInputStream(padded(TWENTY_KB))));

        assertThat(selectionCall.statusCode()).isEqualTo(413);
        assertThat(json.readTree(selectionCall.body()).get("code").asText()).isEqualTo("PAYLOAD_TOO_LARGE");
        assertThat(draftCall.statusCode()).isEqualTo(413);
        assertThat(version(botId)).isEqualTo(version);
        assertThat(storedSelection(botId)).isEqualTo(selection);
    }

    @Test
    void withoutASessionTheAnswerIs401BeforeTheLimit() throws Exception {
        HttpResponse<String> response = send(
                null,
                "/api/v1/bots/" + UUID.randomUUID() + "/selection",
                HttpRequest.BodyPublishers.ofByteArray(padded(TWENTY_KB)));

        assertThat(response.statusCode()).isEqualTo(401);
    }

    @Test
    void theLargestValidDraftStepIsBelow4KbAndPasses() throws Exception {
        Guest guest = signIn();
        String botId = draft(guest);
        String body = largestStepOne();

        MockHttpServletResponse saved = call(guest, json(put("/api/v1/bots/" + botId + "/draft"), body));
        MockHttpServletResponse stepTwo = call(guest, json(put("/api/v1/bots/" + botId + "/draft"), stepTwo()));

        assertThat(body.getBytes(StandardCharsets.UTF_8).length).isLessThan(4096);
        assertThat(stepTwo().getBytes(StandardCharsets.UTF_8).length).isLessThan(4096);
        assertThat(saved.getStatus()).as(saved.getContentAsString()).isEqualTo(200);
        assertThat(stepTwo.getStatus()).as(stepTwo.getContentAsString()).isEqualTo(200);
    }

    @Test
    void aBodyAtTheLimitIsStillReadByTheController() throws Exception {
        Guest guest = signIn();
        String botId = validated(guest, DISCOVERY);
        String body = DISCOVERY.replace("}", ",\"x\":\"" + "a".repeat(16_384 - DISCOVERY.length() - 7) + "\"}");

        HttpResponse<String> response = send(
                guest.bearer(),
                "/api/v1/bots/" + botId + "/selection",
                HttpRequest.BodyPublishers.ofInputStream(
                        () -> new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8))));

        assertThat(body.getBytes(StandardCharsets.UTF_8).length).isEqualTo(16_384);
        // Read whole by the parser: the unknown field "x" is the answer, not the size.
        assertThat(response.statusCode()).isEqualTo(422);
        JsonNode problem = json.readTree(response.body());
        assertThat(problem.get("code").asText()).isEqualTo("BOT_SELECTION_INVALID");
    }

    // ----- helpers -----

    /** Step 1 with every value at its widest: 10 mints of 44 characters, the 7 parameters and a full selection. */
    private static String largestStepOne() {
        String[] mints = new String[10];
        for (int i = 0; i < mints.length; i++) {
            mints[i] =
                    ("Disc" + "ABCDEFGHJK".charAt(i) + "1111111111111111111111111111111111111111111").substring(0, 44);
        }
        String rules = """
                [{"field":"LIQUIDITY","operator":"GTE","value":"999999999999.999999"},
                {"field":"VOLUME_24H","operator":"GTE","value":"999999999999.999999"},
                {"field":"HOLDERS","operator":"GTE","value":"999999999999"},
                {"field":"AGE_MINUTES","operator":"GTE","value":"999999999999"},
                {"field":"RISK_SCORE","operator":"LTE","value":"100"}]""";
        return stepOne(tokens(mints).replace("\"rules\":[]", "\"rules\":" + rules));
    }

    private static byte[] padded(int size) {
        String head = "{\"kind\":\"DISCOVERY\",\"tokens\":[],\"rules\":[],\"pad\":\"";
        return (head + "a".repeat(size - head.length() - 2) + "\"}").getBytes(StandardCharsets.UTF_8);
    }

    private HttpResponse<String> send(String bearer, String path, HttpRequest.BodyPublisher body) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .PUT(body);
        if (bearer != null) {
            request.header("Authorization", bearer);
        }
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
