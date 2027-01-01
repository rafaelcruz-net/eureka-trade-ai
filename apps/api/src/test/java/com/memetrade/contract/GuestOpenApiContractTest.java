package com.memetrade.contract;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

/**
 * NFR12.3: the OpenAPI generated from the code must equal the versioned apps/api/openapi/openapi-guest.yaml, and it
 * must match the C1 and minimal C2 blocks of contract-summary.md. Regenerate with -Dopenapi.write=true.
 */
class GuestOpenApiContractTest extends GuestOpenApiSlice {

    static final Path VERSIONED = Path.of("openapi", "openapi-guest.yaml");

    private String generated;
    private Map<String, Object> spec;

    @BeforeEach
    void generate() throws Exception {
        generated = normalize(generatedYaml());
        if (Boolean.getBoolean("openapi.write")) {
            Files.createDirectories(VERSIONED.getParent());
            Files.writeString(VERSIONED, generated, StandardCharsets.UTF_8);
        }
        spec = new Yaml().load(generated);
    }

    @Test
    void theGeneratedSpecificationEqualsTheVersionedFile() throws Exception {
        assertThat(Files.exists(VERSIONED))
                .as("apps/api/openapi/openapi-guest.yaml is versioned")
                .isTrue();
        assertThat(generated).isEqualTo(normalize(Files.readString(VERSIONED, StandardCharsets.UTF_8)));
    }

    /** 261221-site-comercial U1 (C1, BR2.9): the request for an invite, public and with the same receipt for all. */
    @Test
    void theRequestForAnInviteIsPublicAndHasOneReceipt() {
        Map<String, Object> operation = operation("/api/v1/waitlist/requests", "post");

        assertThat(keys(paths().get("/api/v1/waitlist/requests"))).containsExactly("post");
        assertThat(operation.get("operationId")).isEqualTo("requestInvite");
        assertThat(operation.get("summary"))
                .isEqualTo("Pedido de convite pelo site; sem sessão; o e-mail nunca vai para log");
        assertThat(operation.get("security")).as("no session").isIn(null, List.of());
        assertThat(String.valueOf(operation.get("parameters"))).contains("Idempotency-Key", "required=true", "uuid");
        Map<String, Object> responses = map(operation.get("responses"));
        assertThat(responses.keySet()).containsExactlyInAnyOrder("202", "400", "403", "404", "429");
        assertThat(String.valueOf(responses.get("202"))).contains("InviteRequestReceipt", "application/json");
        assertThat(String.valueOf(responses.get("429"))).contains("Retry-After", "application/problem+json");
        Map<String, Object> body = schema("InviteRequestBody");
        assertThat(body.get("required")).isEqualTo(List.of("email"));
        assertThat(body.get("additionalProperties")).isEqualTo(false);
        assertThat(keys(body.get("properties"))).containsExactly("email");
        assertThat(map(map(body.get("properties")).get("email")).get("maxLength"))
                .isEqualTo(254);
        assertThat(map(map(schema("InviteRequestReceipt").get("properties")).get("status"))
                        .get("enum"))
                .isEqualTo(List.of("RECEIVED"));
    }

    /** 261221-site-comercial U6 (C2): public, without a body in either direction. */
    @Test
    void theCountOfVisitsIsPublicAndHasNoBody() {
        Map<String, Object> operation = operation("/api/v1/site/visits", "post");

        assertThat(keys(paths().get("/api/v1/site/visits"))).containsExactly("post");
        assertThat(operation.get("operationId")).isEqualTo("countSiteVisit");
        assertThat(operation.get("summary"))
                .isEqualTo("Conta uma abertura da página no dia UTC; sem cookie, sem IP, sem corpo");
        assertThat(operation.get("security")).as("no session").isIn(null, List.of());
        assertThat(operation).doesNotContainKey("requestBody");
        assertThat(String.valueOf(operation.get("parameters")))
                .contains("name=Idempotency-Key", "required=true", "uuid")
                .doesNotContainIgnoringCase("user-agent");
        Map<String, Object> responses = map(operation.get("responses"));
        assertThat(responses.keySet()).containsExactlyInAnyOrder("204", "400", "403", "404", "429", "503");
        assertThat(map(responses.get("204"))).doesNotContainKey("content");
        assertThat(String.valueOf(responses.get("429"))).contains("Retry-After", "application/problem+json");
        assertThat(String.valueOf(responses.get("503"))).contains("application/problem+json");
    }

    /** 261229-cadastro-usuario U1 (C1): public, answers without a body and takes only the fields of the registration. */
    @Test
    void theCheckOfARegistrationIsPublicAndAnswersNoValue() {
        String route = "/api/v1/invites/{code}/registration-check";
        Map<String, Object> operation = operation(route, "post");

        assertThat(keys(paths().get(route))).containsExactly("post");
        assertThat(operation.get("operationId")).isEqualTo("checkRegistration");
        assertThat(operation.get("security")).as("no session").isIn(null, List.of());
        assertThat(String.valueOf(operation.get("parameters"))).contains("Idempotency-Key", "required=true", "uuid");
        Map<String, Object> responses = map(operation.get("responses"));
        assertThat(responses.keySet()).containsExactlyInAnyOrder("204", "400", "403", "404", "422", "429", "503");
        assertThat(map(responses.get("204"))).doesNotContainKey("content");
        assertThat(String.valueOf(responses.get("429"))).contains("Retry-After", "application/problem+json");
        Map<String, Object> body = schema("RegistrationInput");
        assertThat(strings(body.get("required")))
                .containsExactlyInAnyOrder("fullName", "email", "country", "birthDate");
        assertThat(body.get("additionalProperties")).isEqualTo(false);
        Map<String, Object> fields = map(body.get("properties"));
        assertThat(fields.keySet()).containsExactlyInAnyOrder("fullName", "email", "country", "birthDate", "cpf");
        assertThat(map(fields.get("fullName")).get("maxLength")).isEqualTo(120);
        assertThat(map(fields.get("email")).get("maxLength")).isEqualTo(254);
        assertThat(map(fields.get("country")).get("pattern")).isEqualTo("^[A-Z]{2}$");
        assertThat(map(fields.get("birthDate")).get("format")).isEqualTo("date");
        assertThat(map(fields.get("cpf")).get("maxLength")).isEqualTo(14);
        assertThat(String.valueOf(map(schema("VerifyRequest").get("properties")).get("registration")))
                .contains("RegistrationInput");
        assertThat(String.valueOf(map(schema("InviteLookup").get("properties")).get("status")))
                .contains("EMAIL_MISSING");
        // SD-10: no answer of the guest api carries what the person typed; the U6 answers its own shape.
        assertThat(generated.split("#/components/schemas/RegistrationInput", -1))
                .as("only the three request bodies point to it (the third is the one of an account that exists, U4)")
                .hasSize(4);
        assertThat(String.valueOf(paths().get("/api/v1/registration")))
                .contains("requestBody")
                .contains("RegistrationInput");
    }

    /** 261229-cadastro-usuario U4 (C2, C4): the standing and the registration, both of the person of the token. */
    @Test
    void theStandingAndTheRegistrationTakeNoAccountAndAnswerNoValueOfARegistration() {
        Map<String, Object> standing = operation("/api/v1/account-standing", "get");
        assertThat(standing.get("operationId")).isEqualTo("getAccountStanding");
        assertThat(standing.get("parameters")).isNull();
        assertThat(String.valueOf(standing.get("security"))).contains("accessToken");
        Map<String, Object> shape = schema("AccountStanding");
        assertThat(shape.get("additionalProperties")).isEqualTo(false);
        assertThat(strings(shape.get("required"))).containsExactlyInAnyOrder("state", "refusalReason");
        assertThat(keys(shape.get("properties"))).containsExactlyInAnyOrder("state", "refusalReason");

        Map<String, Object> complete = operation("/api/v1/registration", "post");
        assertThat(complete.get("operationId")).isEqualTo("completeRegistration");
        assertThat(String.valueOf(complete.get("security"))).contains("accessToken");
        assertThat(String.valueOf(complete.get("parameters")))
                .contains("Idempotency-Key", "required=true", "uuid")
                .doesNotContain("userId", "tenantId");
        Map<String, Object> responses = map(complete.get("responses"));
        assertThat(responses.keySet()).contains("204", "400", "403", "404", "409", "422", "429", "503");
        assertThat(map(responses.get("204"))).doesNotContainKey("content");
        // U7 (C2): a blocked account neither sends, reads nor changes the registration.
        for (String method : List.of("get", "post", "put")) {
            assertThat(String.valueOf(
                            map(operation("/api/v1/registration", method).get("responses"))
                                    .get("403")))
                    .as(method)
                    .contains("ACCOUNT_BLOCKED");
        }
    }

    /** 261229-cadastro-usuario U6 (C3, C8): the own registration, read and changed, and the one inside the copy. */
    @Test
    void theOwnRegistrationIsReadAndChangedAndNoAnswerHasTheWholeCpf() {
        Map<String, Object> read = operation("/api/v1/registration", "get");
        assertThat(read.get("operationId")).isEqualTo("getRegistration");
        assertThat(read.get("parameters")).isNull();
        assertThat(map(read.get("responses")).keySet()).containsExactlyInAnyOrder("200", "401", "403", "404", "503");
        Map<String, Object> shape = schema("Registration");
        String[] fields = {"fullName", "email", "country", "birthDate", "cpfMasked", "version"};
        assertThat(shape.get("additionalProperties")).isEqualTo(false);
        assertThat(keys(shape.get("properties"))).containsExactlyInAnyOrder(fields);
        assertThat(strings(shape.get("required"))).containsExactlyInAnyOrder(fields);
        assertThat(String.valueOf(map(shape.get("properties")).get("cpfMasked")))
                .contains("type=[string, null]");

        Map<String, Object> change = operation("/api/v1/registration", "put");
        assertThat(change.get("operationId")).isEqualTo("changeRegistration");
        assertThat(String.valueOf(change.get("parameters")))
                .contains("Idempotency-Key", "required=true", "uuid")
                .doesNotContain("userId", "tenantId");
        Map<String, Object> responses = map(change.get("responses"));
        assertThat(responses.keySet())
                .containsExactlyInAnyOrder("204", "400", "401", "403", "404", "409", "422", "429", "503");
        assertThat(map(responses.get("204"))).doesNotContainKey("content");
        assertThat(String.valueOf(responses.get("409"))).contains("REGISTRATION_CHANGED", "REGISTRATION_NOT_ACCEPTED");
        assertThat(String.valueOf(responses.get("429"))).contains("Retry-After");
        Map<String, Object> body = schema("RegistrationChange");
        assertThat(body.get("additionalProperties")).isEqualTo(false);
        assertThat(keys(body.get("properties")))
                .containsExactlyInAnyOrder("fullName", "email", "country", "cpf", "version");
        assertThat(strings(body.get("required"))).containsExactlyInAnyOrder("fullName", "email", "country", "version");

        Map<String, Object> summary = schema("AccessSummary");
        assertThat(strings(summary.get("required")))
                .as("absent in a copy made before the registration existed")
                .doesNotContain("registration");
        assertThat(String.valueOf(map(summary.get("properties")).get("registration")))
                .contains("RegistrationCopy", "null");
        assertThat(keys(schema("RegistrationCopy").get("properties")))
                .containsExactlyInAnyOrder("fullName", "email", "country", "birthDate", "cpfMasked");
    }

    /** 261229-cadastro-usuario U4 (C9; BR6.1 to BR6.3): the two reads of positions, without price nor result. */
    @Test
    void thePositionsAreExactTextWithASymbolThatMayBeNull() {
        Map<String, Object> ofABot = operation("/api/v1/bots/{botId}/positions", "get");
        assertThat(ofABot.get("operationId")).isEqualTo("listBotPositions");
        assertThat(keys(ofABot.get("responses"))).contains("200", "404", "503");
        Map<String, Object> real = operation("/api/v1/real/positions", "get");
        assertThat(real.get("operationId")).isEqualTo("listRealPositions");
        assertThat(real.get("parameters")).isNull();
        assertThat(keys(real.get("responses"))).contains("200", "503");
        assertThat(strings(schema("BotPositions").get("required"))).containsExactlyInAnyOrder("mode", "items");
        assertThat(strings(map(map(schema("BotPositions").get("properties")).get("mode"))
                        .get("enum")))
                .containsExactlyInAnyOrder("PAPER", "REAL");
        assertThat(keys(schema("RealPositions").get("properties"))).containsExactly("items");
        for (String item : List.of("BotPosition", "RealOpenPosition")) {
            Map<String, Object> shape = schema(item);
            assertThat(shape.get("additionalProperties")).as(item).isEqualTo(false);
            assertThat(strings(shape.get("required"))).containsExactlyInAnyOrder("mint", "symbol", "quantity");
            assertThat(keys(shape.get("properties"))).containsExactlyInAnyOrder("mint", "symbol", "quantity");
            assertThat(strings(map(map(shape.get("properties")).get("symbol")).get("type")))
                    .containsExactlyInAnyOrder("string", "null");
            assertThat(map(map(shape.get("properties")).get("quantity")).get("type"))
                    .isEqualTo("string");
        }
    }

    /** 261229-cadastro-usuario U4 (BR5.2): the refusal of a buy of a restricted account is a reason of the list. */
    @Test
    void theRefusalOfARestrictedAccountIsAReasonOfTheRejections() {
        assertThat(String.valueOf(
                        map(schema("OrderRejection").get("properties")).get("reasons")))
                .contains("ACCOUNT_RESTRICTED");
    }

    @Test
    void c1RoutesExistAndTheChallengeRequestRejectsUndeclaredFields() {
        assertThat(paths())
                .containsKeys(
                        "/api/v1/auth/challenge", "/api/v1/auth/verify", "/api/v1/auth/refresh", "/api/v1/auth/logout");
        Map<String, Object> challenge = schema("ChallengeRequest");
        assertThat(challenge.get("required")).isEqualTo(List.of("walletAddress"));
        assertThat(challenge.get("additionalProperties")).isEqualTo(false);
        assertThat(strings(schema("VerifyRequest").get("required")))
                .containsExactlyInAnyOrder("walletAddress", "message", "signature", "provider");
        assertThat(strings(schema("GuestSession").get("required")))
                .containsExactlyInAnyOrder("accessToken", "accessTokenExpiresAt", "sessionExpiresAt", "role");
        assertThat(schema("GuestSession").toString()).doesNotContain("refreshToken");
    }

    @Test
    void stateChangingRoutesRequireTheIdempotencyKeyExceptRefresh() {
        for (String route : List.of("/api/v1/auth/challenge", "/api/v1/auth/verify", "/api/v1/auth/logout")) {
            assertThat(String.valueOf(operation(route, "post").get("parameters")))
                    .as(route)
                    .contains("name=Idempotency-Key")
                    .contains("required=true");
        }
        assertThat(operation("/api/v1/auth/refresh", "post").get("parameters")).isNull();
    }

    @Test
    void theMarketValueIsAOneOfDiscriminatedByStatus() {
        Map<String, Object> marketValue = schema("MarketValue");

        assertThat(marketValue).containsKey("oneOf");
        @SuppressWarnings("unchecked")
        Map<String, Object> discriminator = (Map<String, Object>) marketValue.get("discriminator");
        assertThat(discriminator.get("propertyName")).isEqualTo("status");
        assertThat(keys(discriminator.get("mapping"))).containsExactlyInAnyOrder("KNOWN", "UNKNOWN");
        assertThat(strings(schema("KnownValue").get("required")))
                .contains("status", "value", "source", "observedAt", "stale");
    }

    /** U1 shipped the five market fields without risk; U4 completes C2 with the risk summary of each row. */
    @Test
    void theScannerRowHasTheFiveMarketFieldsAndSinceU4TheRisk() {
        Map<String, Object> row = schema("ScannerRow");

        assertThat(keys(row.get("properties")))
                .contains(
                        "chain",
                        "mint",
                        "symbol",
                        "coverage",
                        "price",
                        "liquidity",
                        "volume24h",
                        "holders",
                        "ageMinutes",
                        "risk");
        assertThat(strings(schema("ScannerPage").get("required")))
                .contains("items", "nextCursor", "total", "sources", "excludedByUnknown", "pendingNewTokens");
    }

    /** 261113-trading-real-bot U2 (BR1.8): the scanner page and the detail carry the kind of source and attribution. */
    @Test
    void theScannerAndTheDetailCarryTheDataSourceWithItsAttribution() {
        assertThat(strings(schema("ScannerPage").get("required"))).contains("dataSource");
        assertThat(strings(schema("Assessment").get("required"))).contains("dataSource");
        assertThat(strings(schema("DataSource").get("required"))).containsExactly("kind");
        assertThat(String.valueOf(schema("DataSource"))).contains("REAL").contains("SIMULATED");
        assertThat(strings(schema("Attribution").get("required"))).containsExactlyInAnyOrder("text", "url");
    }

    /** 261201-bot-delete-discovery U2 (C2; functional-spec.md section 5): the deletion, the undo and the additions. */
    @Test
    void theDeletionOfABotAndItsAdditionsAreInTheSpecification() {
        Map<String, Object> delete = operation("/api/v1/bots/{botId}", "delete");
        assertThat(delete.get("operationId")).isEqualTo("deleteBot");
        assertThat(String.valueOf(delete.get("parameters")))
                .contains("name=Idempotency-Key")
                .contains("required=true")
                .contains("name=If-Match");
        assertThat(keys(delete.get("responses"))).contains("200", "404", "409", "503");
        assertThat(String.valueOf(responses("/api/v1/bots/{botId}", "delete").get("409")))
                .contains("BotDeletionRefusedProblem");
        assertThat(keys(responses("/api/v1/bots/{botId}/deletion/undo", "post")))
                .contains("200", "404", "409");
        assertThat(strings(schema("DeletionResult").get("required")))
                .containsExactlyInAnyOrder("outcome", "undoDeadline");
        assertThat(String.valueOf(schema("DeletionResult"))).contains("MARKED").contains("HARD_DELETED");
        assertThat(keys(schema("BotDeletionRefusedProblem").get("properties")))
                .contains("reason", "state", "openPositions", "code", "correlationId");
        assertThat(keys(schema("BotSummary").get("properties"))).contains("deletionKind");
        assertThat(keys(schema("BotDetail").get("properties"))).contains("deletionKind");
        // 261213-canvas-fidelity U3 (BR1.8, NFR15.2): the optional selectionKind of the list, closed enum, only in
        // the summary (the detail already carries tokenSelection.kind).
        assertThat(keys(schema("BotSummary").get("properties"))).contains("selectionKind");
        assertThat(strings(schema("BotSummary").get("required"))).doesNotContain("selectionKind");
        assertThat(strings(map(map(schema("BotSummary").get("properties")).get("selectionKind"))
                        .get("enum")))
                .containsExactlyInAnyOrder("DISCOVERY", "CUSTOM_RULES", "TOKENS");
        assertThat(keys(schema("BotDetail").get("properties"))).doesNotContain("selectionKind");
        assertThat(keys(schema("PaperBotPnlLine").get("properties"))).contains("deletedAt", "linkable");
        assertThat(strings(schema("PaperBotPnlLine").get("required")))
                .contains("linkable")
                .doesNotContain("deletedAt");
        assertThat(keys(schema("RealBotPnlLine").get("properties"))).contains("deletedAt", "linkable");
    }

    /**
     * 261216-web-canvas-fidelity U2 (C1; BR2.2, BR2.4; NFR8.9): the optional lastOrder of the summary of the list, a
     * oneOf of NONE, AT and UNKNOWN by {@code kind}, out of {@code required} (the other routes omit it) and absent from
     * the detail.
     */
    @Test
    void theLastOrderOfTheListIsAnOptionalUnionByKind() {
        assertThat(keys(schema("BotSummary").get("properties"))).contains("lastOrder");
        assertThat(strings(schema("BotSummary").get("required"))).doesNotContain("lastOrder");
        assertThat(String.valueOf(map(schema("BotSummary").get("properties")).get("lastOrder")))
                .contains("#/components/schemas/BotLastOrder");
        assertThat(keys(schema("BotDetail").get("properties"))).doesNotContain("lastOrder");
        Map<String, Object> last = schema("BotLastOrder");
        assertThat(String.valueOf(last.get("oneOf")))
                .contains("BotLastOrderNone", "BotLastOrderAt", "BotLastOrderUnknown");
        assertThat(map(last.get("discriminator")).get("propertyName")).isEqualTo("kind");
        assertThat(keys(map(last.get("discriminator")).get("mapping")))
                .containsExactlyInAnyOrder("NONE", "AT", "UNKNOWN");
        assertThat(strings(schema("BotLastOrderAt").get("required"))).containsExactlyInAnyOrder("kind", "at");
        assertThat(strings(schema("BotLastOrderNone").get("required"))).containsExactly("kind");
        assertThat(strings(schema("BotLastOrderUnknown").get("required"))).containsExactly("kind");
        for (String variant : List.of("BotLastOrderNone", "BotLastOrderAt", "BotLastOrderUnknown")) {
            assertThat(schema(variant).get("additionalProperties")).as(variant).isEqualTo(false);
        }
    }

    /**
     * 261216-web-canvas-fidelity U3 (C2, F2, F4; BR3.1 to BR3.3, BR3.6, BR3.8, BR3.9; NFR8.23): every change of the U3 is
     * additive: the two optional parameters of the previous window, the optional comparison with its union by kind, the
     * optional count of the PAPER orders in the PAPER block, the optional symbol of the token of a ledger entry and the
     * required creation of the account. No account parameter and no value of another mode in the new shapes.
     */
    @Test
    void theU3AdditionsAreOptionalExceptTheCreationOfTheAccount() {
        Map<String, Object> pnl = operation("/api/v1/pnl", "get");
        String parameters = String.valueOf(pnl.get("parameters"));
        assertThat(parameters).contains("previousFrom", "previousTo").doesNotContain("userId", "tenantId");
        for (Object parameter : (List<?>) pnl.get("parameters")) {
            Map<String, Object> each = map(parameter);
            if (List.of("previousFrom", "previousTo").contains(each.get("name"))) {
                assertThat(each.get("required")).as(each.get("name").toString()).isNotEqualTo(true);
            }
        }
        assertThat(keys(schema("PnlReport").get("properties"))).contains("comparison");
        assertThat(strings(schema("PnlReport").get("required"))).doesNotContain("comparison");
        assertThat(strings(schema("PnlPeriodComparison").get("required")))
                .containsExactlyInAnyOrder("current", "previous");
        assertThat(schema("PnlPeriodComparison").get("additionalProperties")).isEqualTo(false);
        Map<String, Object> total = schema("PnlSnapshotTotal");
        assertThat(map(total.get("discriminator")).get("propertyName")).isEqualTo("kind");
        assertThat(keys(map(total.get("discriminator")).get("mapping"))).containsExactlyInAnyOrder("KNOWN", "UNKNOWN");
        assertThat(strings(schema("PnlSnapshotTotalKnown").get("required")))
                .containsExactlyInAnyOrder("kind", "amount");
        assertThat(String.valueOf(
                        map(schema("PnlSnapshotTotalKnown").get("properties")).get("amount")))
                .contains("pattern");
        assertThat(strings(schema("PnlSnapshotTotalUnknown").get("required")))
                .containsExactlyInAnyOrder("kind", "reason");
        assertThat(String.valueOf(schema("PnlSnapshotTotalUnknown").get("properties")))
                .contains("MISSING_SNAPSHOT", "UNKNOWN_SNAPSHOT", "BEFORE_HISTORY", "UNAVAILABLE");

        assertThat(keys(schema("PaperModeBlock").get("properties"))).contains("paperOrders");
        assertThat(strings(schema("PaperModeBlock").get("required"))).doesNotContain("paperOrders");
        assertThat(keys(map(schema("PaperOrders").get("discriminator")).get("mapping")))
                .containsExactlyInAnyOrder("KNOWN", "UNKNOWN");
        assertThat(strings(schema("PaperOrdersKnown").get("required"))).containsExactlyInAnyOrder("kind", "count");
        assertThat(strings(schema("PaperOrdersUnknown").get("required"))).containsExactly("kind");
        assertThat(keys(schema("RealModeBlock").get("properties"))).doesNotContain("paperOrders");

        assertThat(keys(schema("LedgerEntry").get("properties"))).contains("tokenSymbol");
        assertThat(strings(schema("LedgerEntry").get("required"))).doesNotContain("tokenSymbol");
        assertThat(keys(map(schema("LedgerTokenSymbol").get("discriminator")).get("mapping")))
                .containsExactlyInAnyOrder("KNOWN", "UNKNOWN");
        assertThat(strings(schema("LedgerTokenSymbolKnown").get("required")))
                .containsExactlyInAnyOrder("kind", "symbol");
        assertThat(strings(schema("LedgerTokenSymbolUnknown").get("required"))).containsExactly("kind");
        for (String variant : List.of(
                "PnlSnapshotTotalKnown",
                "PnlSnapshotTotalUnknown",
                "PaperOrdersKnown",
                "PaperOrdersUnknown",
                "LedgerTokenSymbolKnown",
                "LedgerTokenSymbolUnknown")) {
            assertThat(schema(variant).get("additionalProperties")).as(variant).isEqualTo(false);
        }

        assertThat(strings(schema("Account").get("required"))).contains("createdAt");
        assertThat(String.valueOf(map(schema("Account").get("properties")).get("createdAt")))
                .contains("date-time");
    }

    /**
     * 261216-web-canvas-fidelity U2 (F2; BR2.5, BR2.6; NFR8.8, NFR8.9): the PAPER equity of the person of the token, a
     * GET without any parameter, its amount as an exact decimal in US$ and its unknown with the four reasons; no account
     * and no value of another mode in the shape.
     */
    @Test
    void thePaperEquityIsAGetWithoutParametersAndAnUnknownWithItsReasons() {
        Map<String, Object> equity = operation("/api/v1/pnl/paper/equity", "get");
        assertThat(equity.get("operationId")).isEqualTo("getPaperEquity");
        assertThat(equity.get("parameters")).isNull();
        assertThat(keys(equity.get("responses"))).contains("200", "403");
        assertThat(keys(paths().get("/api/v1/pnl/paper/equity"))).containsExactly("get");
        Map<String, Object> union = schema("PaperEquity");
        assertThat(map(union.get("discriminator")).get("propertyName")).isEqualTo("kind");
        assertThat(keys(map(union.get("discriminator")).get("mapping"))).containsExactlyInAnyOrder("AT", "UNKNOWN");
        assertThat(strings(schema("PaperEquityAt").get("required")))
                .containsExactlyInAnyOrder("kind", "currency", "amount")
                .doesNotContain("asOf");
        assertThat(keys(schema("PaperEquityAt").get("properties")))
                .containsExactlyInAnyOrder("kind", "currency", "amount", "asOf");
        assertThat(strings(schema("PaperEquityUnknown").get("required")))
                .containsExactlyInAnyOrder("kind", "currency", "reason");
        assertThat(strings(
                        map(map(schema("PaperEquityUnknown").get("properties")).get("reason"))
                                .get("enum")))
                .containsExactlyInAnyOrder("NOT_MARKED", "PRICE_UNKNOWN", "STALE", "READ_FAILED");
        assertThat(String.valueOf(schema("PaperEquityAt")) + schema("PaperEquityUnknown"))
                .doesNotContain("userId", "tenantId", "lamports", "SOL");
    }

    /**
     * 261211-canvas-charts U1 (C1; BR2.2, BR2.8): the series of the P&L PAPER, its period as a closed enum, its four
     * problems and its value as a oneOf of the {@code PnlKnown} of today and {@code PnlSeriesUnknown} by status.
     */
    @Test
    void theSeriesOfThePaperPnlIsInTheSpecification() {
        Map<String, Object> history = operation("/api/v1/pnl/paper/history", "get");
        assertThat(history.get("operationId")).isEqualTo("getPaperPnlHistory");
        assertThat(String.valueOf(history.get("parameters")))
                .contains("name=period")
                .contains("required=true")
                .contains("enum=[1D, 7D, 30D]");
        assertThat(keys(history.get("responses"))).contains("200", "400", "403", "429", "503");
        assertThat(strings(schema("PaperPnlHistory").get("required")))
                .containsExactlyInAnyOrder("period", "bucket", "currency", "hasPaperBot", "points")
                .doesNotContain("firstSnapshotAt");
        assertThat(keys(schema("PaperPnlHistory").get("properties")))
                .doesNotContain("userId", "tenantId", "total", "realized");
        Map<String, Object> value = schema("PnlSeriesValue");
        @SuppressWarnings("unchecked")
        Map<String, Object> discriminator = (Map<String, Object>) value.get("discriminator");
        assertThat(discriminator.get("propertyName")).isEqualTo("status");
        assertThat(String.valueOf(discriminator.get("mapping")))
                .contains("#/components/schemas/PnlKnown")
                .contains("#/components/schemas/PnlSeriesUnknown");
        assertThat(String.valueOf(schema("PnlSeriesUnknown")))
                .contains("PRICE_UNKNOWN")
                .contains("NOT_RECORDED")
                .contains("BEFORE_HISTORY");
        assertThat(String.valueOf(schema("PnlKnown"))).contains("pattern");
    }

    /**
     * 261211-canvas-charts U2 (C2, C3; BR1.7, BR3.1, BR5.3): the required {@code change24h} of every scanner line as a
     * oneOf by status, the orders of the list unchanged, and the trend route with its closed shapes.
     */
    @Test
    void theChangeOfTheScannerLineAndTheTrendRouteAreInTheSpecification() {
        assertThat(strings(schema("ScannerRow").get("required"))).contains("change24h");
        @SuppressWarnings("unchecked")
        Map<String, Object> discriminator =
                (Map<String, Object>) schema("PriceChange24h").get("discriminator");
        assertThat(discriminator.get("propertyName")).isEqualTo("status");
        assertThat(String.valueOf(discriminator.get("mapping")))
                .contains("#/components/schemas/PriceChangeKnown")
                .contains("#/components/schemas/PriceChangeUnknown");
        assertThat(strings(schema("PriceChangeKnown").get("required")))
                .containsExactlyInAnyOrder("status", "ratio", "referenceObservedAt");
        assertThat(String.valueOf(schema("PriceChangeUnknown")))
                .contains("NO_REFERENCE")
                .contains("NO_CURRENT_PRICE")
                .contains("NON_POSITIVE_REFERENCE");
        assertThat(String.valueOf(operation("/api/v1/scanner/tokens", "get").get("parameters")))
                .contains("enum=[AGE, LIQUIDITY, VOLUME_24H, HOLDERS, RISK_SCORE]")
                .doesNotContain("CHANGE");

        Map<String, Object> trends = operation("/api/v1/scanner/trends", "get");
        assertThat(trends.get("operationId")).isEqualTo("getScannerTrends");
        assertThat(String.valueOf(trends.get("parameters")))
                .contains("name=tokens")
                .contains("required=true")
                .contains("maxLength=8000");
        assertThat(keys(trends.get("responses"))).contains("200", "400", "403", "429", "503");
        assertThat(strings(schema("ScannerTrends").get("required"))).containsExactlyInAnyOrder("asOf", "items");
        assertThat(strings(schema("TokenTrend").get("required")))
                .containsExactlyInAnyOrder("chain", "mint", "direction", "points");
        assertThat(keys(schema("TokenTrend").get("properties"))).doesNotContain("userId", "tenantId");
        assertThat(strings(schema("PricePoint").get("required"))).containsExactlyInAnyOrder("at", "price");
        assertThat(String.valueOf(schema("PricePoint"))).contains("pattern");
    }

    /**
     * 261211-canvas-charts U3 (C4; BR3.7, BR4.1, BR4.2): the price series of the token detail, its window as a closed
     * enum, its 404 TOKEN_NOT_FOUND and its value as a oneOf by status, the price as decimal text and the unknown with
     * its three reasons; no account field.
     */
    @Test
    void thePriceSeriesOfTheTokenDetailIsInTheSpecification() {
        Map<String, Object> series = operation("/api/v1/tokens/{chain}/{mint}/price-history", "get");
        assertThat(series.get("operationId")).isEqualTo("getTokenPriceHistory");
        assertThat(String.valueOf(series.get("parameters")))
                .contains("name=chain")
                .contains("name=mint")
                .contains("name=window")
                .contains("enum=[1h, 4h, 1D]");
        assertThat(keys(series.get("responses"))).contains("200", "400", "403", "404", "429", "503");
        assertThat(String.valueOf(responses("/api/v1/tokens/{chain}/{mint}/price-history", "get")
                        .get("404")))
                .contains("TOKEN_NOT_FOUND");
        assertThat(strings(schema("TokenPriceHistory").get("required")))
                .containsExactlyInAnyOrder("window", "bucket", "direction", "points")
                .doesNotContain("firstPointAt");
        assertThat(keys(schema("TokenPriceHistory").get("properties")))
                .contains("firstPointAt")
                .doesNotContain("userId", "tenantId", "account");
        assertThat(strings(schema("PriceSeriesPoint").get("required"))).containsExactlyInAnyOrder("at", "value");
        @SuppressWarnings("unchecked")
        Map<String, Object> discriminator =
                (Map<String, Object>) schema("PriceSeriesValue").get("discriminator");
        assertThat(discriminator.get("propertyName")).isEqualTo("status");
        assertThat(String.valueOf(discriminator.get("mapping")))
                .contains("#/components/schemas/PriceSeriesKnown")
                .contains("#/components/schemas/PriceSeriesUnknown");
        assertThat(strings(schema("PriceSeriesKnown").get("required"))).containsExactlyInAnyOrder("status", "price");
        assertThat(String.valueOf(schema("PriceSeriesKnown"))).contains("pattern");
        assertThat(String.valueOf(schema("PriceSeriesUnknown")))
                .contains("NO_SAMPLE")
                .contains("NOT_RECORDED")
                .contains("BEFORE_HISTORY");
    }

    /**
     * 261201-bot-delete-discovery U4 (C4; functional-spec.md section 7): the close request of a REAL bot, its read, the
     * new reasons of the deletion and the refusal of the U2 documented as no longer answered.
     */
    @Test
    void theCloseRequestOfARealBotAndTheNewReasonsOfTheDeletionAreInTheSpecification() {
        Map<String, Object> post = operation("/api/v1/bots/{botId}/position-close-requests", "post");
        assertThat(post.get("operationId")).isEqualTo("requestPositionClose");
        assertThat(String.valueOf(post.get("parameters")))
                .contains("name=Idempotency-Key")
                .contains("required=true");
        assertThat(keys(post.get("responses"))).contains("202", "404", "409", "503");
        assertThat(String.valueOf(responses("/api/v1/bots/{botId}/position-close-requests", "post")
                        .get("409")))
                .contains("BOT_STATE_FORBIDS_CLOSE")
                .contains("REAL_DISABLED")
                .contains("CLOSE_REQUEST_ALREADY_OPEN")
                .contains("ORDER_IN_PROGRESS")
                .contains("NO_OPEN_POSITIONS");
        assertThat(String.valueOf(responses("/api/v1/bots/{botId}/position-close-requests", "post")
                        .get("503")))
                .contains("POSITIONS_UNAVAILABLE");
        assertThat(keys(responses("/api/v1/bots/{botId}/position-close-requests/{requestId}", "get")))
                .contains("200", "404");
        assertThat(strings(schema("CloseRequest").get("required")))
                .containsExactlyInAnyOrder("requestId", "status", "positions");
        assertThat(String.valueOf(schema("CloseRequest")))
                .contains("OPEN")
                .contains("COMPLETED")
                .contains("PARTIALLY_FAILED");
        assertThat(String.valueOf(schema("CloseRequestPosition")))
                .contains("CLOSING")
                .contains("CLOSED")
                .contains("FAILED")
                .contains("NO_ROUTE")
                .contains("failureReason");
        assertThat(String.valueOf(schema("BotDeletionRefusedProblem")))
                .contains("CLOSE_PENDING")
                .contains("ORDER_IN_PROGRESS")
                .contains("não é mais devolvido");
        assertThat(String.valueOf(responses("/api/v1/bots/{botId}", "delete").get("503")))
                .contains("POSITIONS_UNAVAILABLE");
    }

    /**
     * 261201-bot-delete-discovery U4, review iteration 1 (findings 2 and 3): the preview of the positions before the
     * request (F6 item 1, BR5.2), the planned quantity of each position, the request already open named in its 409 and
     * the open request of the bot in its read, so the screen follows it after a reload.
     */
    @Test
    void thePreviewThePlannedQuantityAndTheOpenRequestAreInTheSpecification() {
        Map<String, Object> preview = operation("/api/v1/bots/{botId}/position-close-requests/preview", "get");
        assertThat(preview.get("operationId")).isEqualTo("previewPositionClose");
        assertThat(keys(preview.get("responses"))).contains("200", "404", "409", "503");
        assertThat(String.valueOf(responses("/api/v1/bots/{botId}/position-close-requests/preview", "get")
                        .get("409")))
                .contains("BOT_STATE_FORBIDS_CLOSE");
        assertThat(String.valueOf(responses("/api/v1/bots/{botId}/position-close-requests/preview", "get")
                        .get("503")))
                .contains("POSITIONS_UNAVAILABLE");
        assertThat(strings(schema("CloseRequestPreview").get("required"))).containsExactly("positions");
        assertThat(strings(schema("CloseRequestPreviewPosition").get("required")))
                .containsExactlyInAnyOrder("mint", "availableBaseUnits");
        assertThat(String.valueOf(schema("CloseRequestPreviewPosition"))).contains("type=string");
        assertThat(strings(schema("CloseRequestPosition").get("required"))).contains("plannedBaseUnits");
        assertThat(keys(schema("CloseRequestRefusedProblem").get("properties"))).contains("requestId", "code");
        assertThat(String.valueOf(responses("/api/v1/bots/{botId}/position-close-requests", "post")
                        .get("409")))
                .contains("CloseRequestRefusedProblem");
        assertThat(keys(schema("BotDetail").get("properties"))).contains("openCloseRequestId");
        assertThat(strings(schema("BotDetail").get("required"))).doesNotContain("openCloseRequestId");
    }

    /**
     * 261213-canvas-fidelity U2 (C1; BR1.9, NFR8.1): the optional query parameter {@code search} of the list, a plain
     * string without pattern nor maxLength (the server trims before it validates, so " bonk " is valid).
     */
    @Test
    void theListOfTheScannerAcceptsTheOptionalTokenSearch() {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> parameters = (List<Map<String, Object>>)
                operation("/api/v1/scanner/tokens", "get").get("parameters");
        Map<String, Object> search = parameters.stream()
                .filter(parameter -> "search".equals(parameter.get("name")))
                .findFirst()
                .orElseThrow();

        assertThat(search.get("in")).isEqualTo("query");
        assertThat(search.get("required")).isEqualTo(false);
        Map<String, Object> searchSchema = map(search.get("schema"));
        assertThat(searchSchema.get("type")).isEqualTo("string");
        assertThat(searchSchema).doesNotContainKeys("pattern", "maxLength", "minLength");
        assertThat(parameters).extracting(parameter -> parameter.get("name")).doesNotHaveDuplicates();
    }

    /** U4 additions to C2 (functional-spec.md, "Acréscimos a contratos"). */
    @Test
    @org.junit.jupiter.api.Tag("u4")
    void theU4AdditionsToC2AreInTheSpecification() {
        assertThat(String.valueOf(schema("SourceStatus"))).contains("PENDING");
        assertThat(strings(schema("SourceStatus").get("required"))).doesNotContain("lastUpdatedAt");
        assertThat(keys(schema("Assessment").get("properties")))
                .contains("computedAt", "bandRaisedByUnknown", "inValidation", "decisionHint", "factors");
        assertThat(keys(schema("SourceUnavailableProblem").get("properties"))).contains("sources", "code");
        assertThat(keys(schema("KnownValue").get("properties"))).contains("divergence");
        assertThat(schema("RiskSummary")).containsKey("oneOf");
        assertThat(String.valueOf(operation("/api/v1/scanner/tokens", "get").get("responses")))
                .contains("429")
                .contains("503");
        assertThat(paths()).containsKey("/api/v1/tokens/{chain}/{mint}/assessment");
        assertThat(String.valueOf(operation("/api/v1/scanner/tokens", "get").get("parameters")))
                .contains("name=minLiquidity")
                .contains("name=maxRiskScore")
                .doesNotContain("name=parameters");
    }

    /** U3 corrections and additions to C1 and C3 (functional-spec.md "Acréscimos e correções a contratos"). */
    @Test
    @org.junit.jupiter.api.Tag("u3")
    void theU3AdditionsToC1AndC3AreInTheSpecification() {
        Map<String, Object> verify = schema("VerifyRequest");
        assertThat(keys(verify.get("properties"))).contains("inviteCode", "acceptedTermsVersion");
        assertThat(strings(verify.get("required"))).doesNotContain("inviteCode", "acceptedTermsVersion");
        assertThat(verify.get("additionalProperties")).isEqualTo(false);
        assertThat(String.valueOf(verify)).contains("maxLength=32").doesNotContain("tenantId");
        Map<String, Object> verifyResponses = responses("/api/v1/auth/verify", "post");
        assertThat(verifyResponses.keySet()).contains("401", "403", "404", "409", "422");
        assertThat(String.valueOf(verifyResponses.get("409"))).contains("WALLET_ALREADY_LINKED");
        assertThat(String.valueOf(verifyResponses.get("422")))
                .contains("INVITE_INVALID")
                .contains("TENANT_INACTIVE")
                .contains("TERMS_NOT_ACCEPTED");
        assertThat(String.valueOf(verifyResponses.get("404"))).contains("INVITE_NOT_FOUND");

        Map<String, Object> lookup = operation("/api/v1/invites/{code}", "get");
        assertThat(lookup.get("security")).isNull();
        assertThat(responses("/api/v1/invites/{code}", "get").keySet()).containsExactlyInAnyOrder("200", "404", "429");
        assertThat(String.valueOf(responses("/api/v1/invites/{code}", "get").get("429")))
                .contains("Retry-After");
        assertThat(strings(schema("InviteLookup").get("required")))
                .containsExactlyInAnyOrder(
                        "status", "expiresAt", "termsVersion", "termsText", "riskNoticeText", "registrationRequired");
        assertThat(keys(schema("InviteLookup").get("properties"))).doesNotContain("tenantId", "inviteId", "code");

        assertThat(String.valueOf(operation("/api/v1/account", "get").get("security")))
                .contains("accessToken");
        Map<String, Object> account = schema("Account");
        assertThat(strings(account.get("required")))
                // 261216-web-canvas-fidelity U3 (BR3.9): createdAt is required since the U3.
                .containsExactlyInAnyOrder(
                        "walletAddressMasked", "provider", "sessionExpiresAt", "realMode", "createdAt");
        assertThat(String.valueOf(account.get("properties")))
                .contains("UNAVAILABLE")
                .contains("acceptedTerms");
        assertThat(strings(schema("AcceptedTerms").get("required")))
                .contains("version", "acceptedAt", "termsText", "riskNoticeText");
        assertThat(operation("/api/v1/account", "get").get("parameters")).isNull();
    }

    /** U7 (C5, functional-spec.md "Acréscimos e correções a contratos"; NFR6.3). */
    @Test
    @org.junit.jupiter.api.Tag("u7")
    void theRoutesOfC5AndTheirU7AdditionsAreInTheSpecification() {
        assertThat(paths())
                .containsKeys(
                        "/api/v1/bots/{botId}/trades",
                        "/api/v1/bots/{botId}/day-usage",
                        "/api/v1/ledger",
                        "/api/v1/pnl",
                        "/api/v1/reconciliation",
                        "/api/v1/reconciliation/run");
        assertThat(String.valueOf(schema("LedgerEntry"))).contains("FUNDING").contains("COMPENSATION");
        assertThat(keys(schema("PaperTrade").get("properties")))
                .contains(
                        "requestedQuantity",
                        "filledQuantity",
                        "status",
                        "notFilledReason",
                        "spreadPct",
                        "impactPct",
                        "liquidityConsumedPct",
                        "marketSource",
                        "marketObservedAt",
                        "limitsVersion",
                        "idempotencyKey");
        assertThat(strings(schema("PnlReport").get("required"))).contains("empty", "unrealizedAsOf", "partial");
        assertThat(schema("PnlAmount")).containsKey("oneOf");
        assertThat(String.valueOf(schema("PnlUnknown")))
                .contains("PRICE_UNKNOWN")
                .contains("NO_LIQUIDITY");
        assertThat(String.valueOf(schema("ReconciliationDivergence")))
                .contains("POSITION_MISMATCH")
                .contains("SUMMARY_MISMATCH");
        assertThat(keys(schema("DayUsage").get("properties")))
                .containsExactlyInAnyOrder("exposure", "dayLoss", "utcDay");
        assertThat(String.valueOf(
                        operation("/api/v1/reconciliation/run", "post").get("parameters")))
                .contains("name=Idempotency-Key")
                .contains("required=true");
        assertThat(String.valueOf(
                        responses("/api/v1/reconciliation/run", "post").get("429")))
                .contains("Retry-After");
    }

    /** U7 (BR4.3, NFR6.3): no route changes or deletes the ledger; only "check now" is a POST, and it only reads. */
    @Test
    @org.junit.jupiter.api.Tag("u7")
    void noWriteVerbExistsUnderTheLedgerThePnlAndTheTrades() {
        paths().forEach((path, item) -> {
            if (path.startsWith("/api/v1/ledger")
                    || path.startsWith("/api/v1/pnl")
                    || path.contains("/trades")
                    || path.contains("/day-usage")
                    || path.equals("/api/v1/reconciliation")) {
                assertThat(keys(item)).as(path).containsExactly("get");
            }
        });
        assertThat(keys(paths().get("/api/v1/reconciliation/run"))).containsExactly("post");
    }

    /** U6 (C21 with the additive fields of Q10; BR4.1, BR4.2; NFR6.2): only GET, 404 and 400 documented. */
    @Test
    @org.junit.jupiter.api.Tag("u6")
    void theRejectionsRouteOfC21IsOnlyGetWithItsAdditiveFields() {
        String route = "/api/v1/bots/{botId}/rejections";
        assertThat(paths()).containsKey(route);
        assertThat(keys(paths().get(route))).containsExactly("get");
        assertThat(String.valueOf(operation(route, "get").get("security"))).contains("accessToken");
        assertThat(responses(route, "get").keySet()).contains("200", "400", "404");
        assertThat(String.valueOf(operation(route, "get").get("parameters")))
                .contains("name=cursor")
                .contains("name=limit")
                .doesNotContain("name=parameters")
                .doesNotContain("tenantId");
        assertThat(strings(schema("RejectionPage").get("required")))
                .contains("items", "nextCursor", "total", "totalCapped");
        Map<String, Object> rejection = schema("OrderRejection");
        assertThat(strings(rejection.get("required")))
                .contains("rejectionId", "decisionId", "reasons", "limitsVersion", "evaluatedAt")
                .contains("pauseTriggers", "details", "market");
        assertThat(String.valueOf(rejection.get("properties")))
                .contains("INSUFFICIENT_PAPER_BALANCE")
                .contains("DRAWDOWN")
                .contains("DAILY_LOSS");
        assertThat(strings(schema("RejectionReasonDetail").get("required")))
                .containsExactlyInAnyOrder("reason", "measured", "limit", "unit");
        assertThat(String.valueOf(schema("RejectionMarket").get("properties")))
                .contains("MarketValue")
                .contains("estimatedSlippagePct")
                .contains("orderValue");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> responses(String path, String method) {
        return (Map<String, Object>) operation(path, method).get("responses");
    }

    @Test
    void everyOperationOfTheSpecificationIsInTheTenancyRouteRegistry() throws Exception {
        java.util.Set<String> operations = new java.util.HashSet<>();
        paths().forEach((path, item) ->
                keys(item).forEach(method -> operations.add(method.toUpperCase() + " " + path)));

        // Administrative routes (scope ADMIN, U2) live in openapi-admin.yaml, checked by AdminOpenApiContractTest.
        java.util.Set<String> registered = new java.util.HashSet<>();
        com.memetrade.tenancy.RouteRegistry.load().routes().stream()
                .filter(entry -> !"ADMIN".equals(entry.scope()))
                .forEach(entry -> registered.add(entry.key()));

        assertThat(registered).containsExactlyInAnyOrderElementsOf(operations);
    }

    @Test
    void theGuestSpecificationHasNoAdministrativeRouteAndNoRealMode() {
        assertThat(paths().keySet()).noneMatch(path -> path.startsWith("/api/v1/admin"));
        // 261113-trading-real-bot: the REAL exists only under /api/v1/real/ (contract-summary.md "Modo"); every other
        // route stays PAPER and no route takes a "mode" query parameter.
        // 261121-paper-real-unico U1 (C1, C2, C4, BR1.9): the single view of the two modes names the REAL in the
        // creation (market and 409 REAL_NOT_ELIGIBLE), the eligibility, the refused limits of a REAL bot and the P&L
        // by mode, the owned exceptions of contract-summary.md.
        java.util.Set<String> unified = java.util.Set.of(
                "/api/v1/bots",
                "/api/v1/bots/real-eligibility",
                "/api/v1/bots/{botId}/limits",
                "/api/v1/pnl/by-mode",
                // 261121-paper-real-unico U3 (C5, C6): the lines of a REAL bot and the comparison.
                "/api/v1/bots/{botId}/pnl/lines",
                "/api/v1/pnl/compare",
                // 261201-bot-delete-discovery U2 (C2): the deletion names its refusal REAL_DELETE_NOT_AVAILABLE.
                "/api/v1/bots/{botId}",
                // 261201-bot-delete-discovery U3 (C3; functional-spec.md section 5): the validation of the draft, the
                // edit of the selection and the activation name their refusal REAL_DISCOVERY_ACCEPTANCE_REQUIRED.
                "/api/v1/bots/{botId}/draft",
                "/api/v1/bots/{botId}/selection",
                "/api/v1/bots/{botId}/commands/{command}",
                // 261201-bot-delete-discovery U4 (C4): the close request of a REAL bot and its read (REAL_DISABLED).
                "/api/v1/bots/{botId}/position-close-requests",
                "/api/v1/bots/{botId}/position-close-requests/{requestId}",
                "/api/v1/bots/{botId}/position-close-requests/preview",
                // 261229-cadastro-usuario U4 (C9): the positions of a bot name the mode of the bot.
                "/api/v1/bots/{botId}/positions");
        paths().forEach((path, item) -> {
            if (!path.startsWith("/api/v1/real/") && !unified.contains(path)) {
                assertThat(String.valueOf(item)).as(path).doesNotContain("REAL");
            }
        });
        assertThat(generated).doesNotContain("name: mode");
    }

    /**
     * 261201-bot-delete-discovery U3 (C3; BR1.1, BR1.2, BR1.9; NFR9): the acceptance travels in the body of the draft
     * and of the selection as an optional boolean, and the three routes document the 422
     * {@code REAL_DISCOVERY_ACCEPTANCE_REQUIRED}.
     */
    @Test
    void c3TheAcceptanceOfTheRealDiscoveryIsInTheDraftAndTheSelection() {
        assertThat(String.valueOf(properties("DraftStepRequest").get("realDiscoveryAccepted")))
                .contains("type=boolean");
        assertThat(String.valueOf(properties("TokenSelection").get("realDiscoveryAccepted")))
                .contains("type=boolean");
        assertThat(strings(schema("DraftStepRequest").get("required"))).doesNotContain("realDiscoveryAccepted");
        assertThat(String.valueOf(responses("/api/v1/bots/{botId}/draft", "put").get("422")))
                .contains("REAL_DISCOVERY_ACCEPTANCE_REQUIRED");
        assertThat(String.valueOf(
                        responses("/api/v1/bots/{botId}/selection", "put").get("422")))
                .contains("REAL_DISCOVERY_ACCEPTANCE_REQUIRED");
        assertThat(String.valueOf(responses("/api/v1/bots/{botId}/commands/{command}", "post")
                        .get("422")))
                .contains("REAL_DISCOVERY_ACCEPTANCE_REQUIRED");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> properties(String schemaName) {
        return (Map<String, Object>) schema(schemaName).get("properties");
    }

    /** 261121-paper-real-unico U1 (C1, BR1.1, BR1.3, BR2.4, BR1.9; regra de posse 5): the creation in a mode. */
    @Test
    void c1TheCreationTakesTheMarketAndRefusesARealPersonNotEligibleWith409() {
        Map<String, Object> created = responses("/api/v1/bots", "post");
        assertThat(created.keySet()).contains("201", "409", "422", "503");
        assertThat(String.valueOf(created.get("409")))
                .contains("REAL_NOT_ELIGIBLE")
                .contains("KILL_SWITCH")
                .contains("NOT_RELEASED")
                .contains("QUARANTINE");
        assertThat(String.valueOf(schema("CreateBotRequest").get("properties"))).contains("market");
        for (String bot : List.of("BotSummary", "BotDetail")) {
            @SuppressWarnings("unchecked")
            Map<String, Object> mode =
                    (Map<String, Object>) ((Map<String, Object>) schema(bot).get("properties")).get("mode");
            assertThat(mode.get("deprecated")).as(bot).isEqualTo(true);
            assertThat(strings(mode.get("enum"))).as(bot).containsExactlyInAnyOrder("PAPER", "REAL");
        }
        assertThat(String.valueOf(
                        responses("/api/v1/bots/{botId}/limits", "post").get("422")))
                .contains("REAL");
        assertThat(String.valueOf(schema("Decision").get("properties"))).contains("limites da conta");
    }

    /** 261121-paper-real-unico U1 (C2, C3): the eligibility and the REAL limits of the account. */
    @Test
    void c2AndC3TheEligibilityAndTheLimitsOfTheAccount() {
        assertThat(paths()).containsKeys("/api/v1/bots/real-eligibility", "/api/v1/real/account-limits");
        assertThat(strings(schema("RealEligibility").get("required"))).containsExactly("available");
        assertThat(keys(schema("RealEligibility").get("properties")))
                .containsExactlyInAnyOrder("available", "reason", "effectiveAt", "action");
        assertThat(responses("/api/v1/bots/real-eligibility", "get").keySet()).contains("200", "503");
        assertThat(keys(schema("RealAccountLimitsView").get("properties")))
                .containsExactlyInAnyOrder("currency", "cap", "orderMax", "dailyBuys", "dailyLoss");
        assertThat(responses("/api/v1/real/account-limits", "get").keySet()).contains("200", "409", "503");
        assertThat(String.valueOf(schema("LimitUnknown"))).contains("NOT_DEFINED");
    }

    /** 261121-paper-real-unico U1 (C4, BR5.1, BR5.8; regra de posse 6 e 7): only the period and two blocks. */
    @Test
    void c4TheAnswerByModeHasOnlyThePeriodAndTwoBlocksAndNoGeneralTotal() {
        assertThat(paths()).containsKey("/api/v1/pnl/by-mode");
        Map<String, Object> byMode = schema("PnlByMode");
        assertThat(keys(byMode.get("properties"))).containsExactlyInAnyOrder("period", "paper", "real");
        // 261121-paper-real-unico U3 (BR3.1): with market only the block asked comes, so paper and real are optional.
        assertThat(strings(byMode.get("required"))).containsExactly("period");
        assertThat(schema("PaperModeBlockResult")).containsKey("oneOf");
        assertThat(schema("RealModeBlockResult")).containsKey("oneOf");
        assertThat(String.valueOf(schema("PaperModeBlock").get("properties")))
                .contains("USD")
                .doesNotContain("SOL");
        assertThat(String.valueOf(schema("RealModeBlock").get("properties")))
                .contains("SOL")
                .doesNotContain("USD");
        assertThat(strings(schema("RealModeBlock").get("required"))).contains("unowned");
        assertThat(strings(schema("ModeBlockUnavailable").get("required")))
                .containsExactlyInAnyOrder("status", "market", "currency", "code", "correlationId");
        assertThat(String.valueOf(schema("RealModeBlock")).toLowerCase(java.util.Locale.ROOT))
                .doesNotContain("address")
                .doesNotContain("wallet");
        assertThat(String.valueOf(operation("/api/v1/pnl/by-mode", "get").get("parameters")))
                .contains("name=period")
                .contains("name=from")
                .contains("name=to")
                .contains("name=market");
    }

    /**
     * 261121-paper-real-unico U3 (BR3.1, BR4.3, BR5.2, BR6.2, NFR3.7, NFR4.1, NFR4.2, NFR7.4): C4 takes {@code market}
     * (PAPER or REAL) and RANGE; {@code listBots} takes {@code market} and answers the two counts of bots; C5 answers
     * 200, 400, 404 and 503; C6 answers 200, 400, 404 and 422; no field of an address or a signature in C4, C5 and C6;
     * no general total anywhere and no money in {@code BotPage}.
     */
    @Test
    void u3TheMarketTheLinesAndTheComparisonWithoutAddressAndWithoutGeneralTotal() {
        String byModeParameters =
                String.valueOf(operation("/api/v1/pnl/by-mode", "get").get("parameters"));
        assertThat(byModeParameters).contains("PAPER").contains("REAL").contains("RANGE");
        assertThat(String.valueOf(operation("/api/v1/bots", "get").get("parameters")))
                .contains("name=market");
        assertThat(keys(schema("BotPage").get("properties")))
                .contains("matchingCount", "totalCount")
                .doesNotContain("total", "totalLamports", "realized", "pnl");
        // 261121-paper-real-unico U4 (C7, BR5.3, NFR6.2): the flag of the own quantity, a boolean always sent by the
        // server but out of `required`, so the type of the web accepts an api before the U4; no money in BotPage.
        assertThat(map(map(schema("BotPage").get("properties")).get("realOwnQuantitySell"))
                        .get("type"))
                .isEqualTo("boolean");
        assertThat(String.valueOf(schema("BotPage").get("required"))).doesNotContain("realOwnQuantitySell");
        Map<String, Object> lines = operation("/api/v1/bots/{botId}/pnl/lines", "get");
        assertThat(lines.get("operationId")).isEqualTo("listBotPnlLines");
        assertThat(keys(lines.get("responses"))).contains("200", "400", "404", "503");
        // 261201-bot-delete-discovery U2 (C2, BR6.1): the page of a deleted bot says so and has no link.
        assertThat(keys(schema("RealBotPnlLinePage").get("properties")))
                .containsExactlyInAnyOrder("currency", "items", "nextCursor", "deletedAt", "linkable");
        assertThat(strings(
                        map(map(schema("RealBotPnlLineItem").get("properties")).get("origin"))
                                .get("enum")))
                .containsExactly("BOT", "LIQUIDATION", "CONDITIONAL", "SOLD_BY_OTHER_BOT");
        Map<String, Object> compare = operation("/api/v1/pnl/compare", "get");
        assertThat(compare.get("operationId")).isEqualTo("comparePaperAndRealBots");
        assertThat(keys(compare.get("responses"))).contains("200", "400", "404", "422");
        assertThat(keys(schema("PnlComparison").get("properties")))
                .containsExactlyInAnyOrder("period", "paper", "real");
        assertThat(keys(schema("PaperComparisonSide").get("properties"))).contains("disclaimer");
        assertThat(keys(schema("RealComparisonSide").get("properties"))).doesNotContain("disclaimer");
        for (String name : List.of(
                "PnlByMode",
                "RealBotPnlLinePage",
                "RealBotPnlLineItem",
                "PnlComparison",
                "PaperComparisonSide",
                "RealComparisonSide")) {
            String text = String.valueOf(schema(name).get("properties")).toLowerCase(java.util.Locale.ROOT);
            assertThat(text).as(name).doesNotContain("address").doesNotContain("signature");
            assertThat(keys(schema(name).get("properties")))
                    .as(name)
                    .doesNotContain("total", "grandTotal", "difference", "percent", "winner", "ranking");
        }
    }

    /**
     * 261121-paper-real-unico U2 (BR5.6, BR10.3, NFR3.8, NFR4.1): the reasons of the line "Sem bot" are the three of the
     * U2 (SURPLUS_WITHOUT_OWNER is gone); C4 and {@code GET /api/v1/real/pnl} carry no address nor signature field and
     * no general total; the fees of the REAL block are no longer "already in the realized".
     */
    @Test
    void u2TheReasonsWithoutOwnerTheRealPnlWithoutAddressAndNoGeneralTotal() {
        String unowned = String.valueOf(schema("UnownedPnlLine"));
        assertThat(unowned)
                .contains("UNOWNED_EXCESS")
                .contains("UNOWNED_NO_COST")
                .contains("ORDER_RECORD_MISSING")
                .doesNotContain("[SURPLUS_WITHOUT_OWNER");
        // Regression of the U1 defect: the enum belongs to the items, never to the array (which typed it as a string).
        Map<String, Object> reasons =
                map(map(schema("UnownedPnlLine").get("properties")).get("reasons"));
        assertThat(reasons).doesNotContainKey("enum");
        assertThat(strings(map(reasons.get("items")).get("enum")))
                .containsExactly("UNOWNED_EXCESS", "UNOWNED_NO_COST", "ORDER_RECORD_MISSING");
        assertThat(String.valueOf(schema("RealModeBlock"))).doesNotContain("já incluídas no realizado");
        for (String name : List.of("RealModeBlock", "RealBotPnlLine", "UnownedPnlLine", "RealPnl", "RealPnlPosition")) {
            String text = String.valueOf(schema(name).get("properties")).toLowerCase(java.util.Locale.ROOT);
            assertThat(text).as(name).doesNotContain("address").doesNotContain("signature");
        }
        assertThat(keys(schema("PnlByMode").get("properties"))).doesNotContain("total", "totalLamports");
        assertThat(String.valueOf(schema("ModeBlockUnavailable"))).contains("RECONCILIATION_MISMATCH");
    }

    @SuppressWarnings("unchecked")
    private static List<String> strings(Object value) {
        return (List<String>) value;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object value) {
        return (Map<String, Object>) value;
    }

    @SuppressWarnings("unchecked")
    private static java.util.Set<String> keys(Object map) {
        return ((Map<String, Object>) map).keySet();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> paths() {
        return (Map<String, Object>) spec.get("paths");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> operation(String path, String method) {
        return (Map<String, Object>) ((Map<String, Object>) paths().get(path)).get(method);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> schema(String name) {
        Map<String, Object> components = (Map<String, Object>) spec.get("components");
        Map<String, Object> schemas = (Map<String, Object>) components.get("schemas");
        assertThat(schemas).as("schema " + name).containsKey(name);
        return (Map<String, Object>) schemas.get(name);
    }

    /** LF line endings and a trailing newline; the servers block depends on the random test port. */
    static String normalize(String yaml) {
        String lf = yaml.replace("\r\n", "\n").replaceAll("(?m)^servers:\\n(?:[ -].*\\n)*", "");
        return lf.endsWith("\n") ? lf : lf + "\n";
    }
}
