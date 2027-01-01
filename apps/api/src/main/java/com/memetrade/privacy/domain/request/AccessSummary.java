package com.memetrade.privacy.domain.request;

import com.memetrade.identity.api.PersonDataPort.AcceptedVersion;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The Access summary (entities.md AccessSummary, BR4.8): only data of the person of the request, assembled through J1
 * to J4 and the requests of that person, never a full wallet. Kept as a snapshot when an ACCESS request is DONE with
 * the release.
 */
public record AccessSummary(
        String walletMasked,
        String provider,
        Instant accountCreatedAt,
        Optional<Instant> lastLoginAt,
        List<AcceptedVersion> acceptedVersions,
        long botCount,
        long paperOrderCount,
        long feedbackCount,
        List<RequestLine> requests,
        CopiedRegistration registration) {

    public AccessSummary {
        Objects.requireNonNull(walletMasked, "walletMasked");
        Objects.requireNonNull(provider, "provider");
        Objects.requireNonNull(accountCreatedAt, "accountCreatedAt");
        Objects.requireNonNull(lastLoginAt, "lastLoginAt");
        acceptedVersions = List.copyOf(acceptedVersions);
        requests = List.copyOf(requests);
        Objects.requireNonNull(registration, "registration");
        if (botCount < 0 || paperOrderCount < 0 || feedbackCount < 0) {
            throw new IllegalArgumentException("The counts of an Access summary are never negative");
        }
    }

    /**
     * The registration of the person in the copy (261229-cadastro-usuario U6, BR5.1). A copy made before the
     * registration existed, or left by a deletion, says nothing about it, which is not the same as having none.
     */
    public sealed interface CopiedRegistration {

        /** @param cpfMasked empty when the person has no CPF; never the whole number */
        record Present(String fullName, String email, String country, LocalDate birthDate, Optional<String> cpfMasked)
                implements CopiedRegistration {
            public Present {
                Objects.requireNonNull(fullName, "fullName");
                Objects.requireNonNull(email, "email");
                Objects.requireNonNull(country, "country");
                Objects.requireNonNull(birthDate, "birthDate");
                Objects.requireNonNull(cpfMasked, "cpfMasked");
            }

            /** Never a value of the person. */
            @Override
            public String toString() {
                return "Present[hidden]";
            }
        }

        /** The person had no registration when the copy was made. */
        record None() implements CopiedRegistration {}

        /** The copy does not talk about it. */
        record NotSaid() implements CopiedRegistration {}
    }

    /** One request of the person in the summary: never its text. */
    public record RequestLine(DataRequestType type, DataRequestStatus status, Instant receivedAt) {
        public RequestLine {
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(status, "status");
            Objects.requireNonNull(receivedAt, "receivedAt");
        }
    }
}
