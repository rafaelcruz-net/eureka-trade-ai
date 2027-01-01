package com.memetrade.identity.api;

import com.memetrade.identity.api.AccountStanding.State;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * The people with an account in use, for the administrator (261229-cadastro-usuario U6, C8, BR4.1 to BR4.6). It is a
 * read across tenants by design, and it refuses any other role by itself (SD-2). Nothing asked here is stored.
 */
public interface UserDirectory {

    /**
     * One page, the newest accounts first.
     *
     * @throws com.memetrade.shared.error.ApiException {@code 403 FORBIDDEN_ROLE} for who is not an administrator, before
     *     anything is read
     * @throws UserDirectoryUnavailable when the database fails
     */
    UserPage page(Query query, Principal administrator);

    /**
     * @param state only the accounts in this state; empty for all
     * @param term a part of the name or of the e-mail, or the whole address of the wallet; already trimmed
     * @param after the last account seen
     */
    record Query(Optional<State> state, Optional<String> term, Optional<Position> after, int limit) {

        public Query {
            Objects.requireNonNull(state, "state");
            Objects.requireNonNull(term, "term");
            Objects.requireNonNull(after, "after");
            if (limit < 1) {
                throw new IllegalArgumentException("A page has at least one row");
            }
        }

        /** Never the term (BR4.5). */
        @Override
        public String toString() {
            return "Query[state=" + state + ", limit=" + limit + "]";
        }
    }

    /** Where a page ended: nothing of the search is in it. */
    record Position(Instant createdAt, UUID userId) {
        public Position {
            Objects.requireNonNull(createdAt, "createdAt");
            Objects.requireNonNull(userId, "userId");
        }
    }

    record UserPage(List<UserRow> items, Optional<Position> next) {
        public UserPage {
            items = List.copyOf(items);
            Objects.requireNonNull(next, "next");
        }
    }

    /** One account. It has no place for the whole CPF, its encryption or its mark. */
    record UserRow(
            UUID userId,
            String walletAddress,
            Instant createdAt,
            State state,
            Optional<RegisteredPerson> registration) {
        public UserRow {
            Objects.requireNonNull(userId, "userId");
            Objects.requireNonNull(walletAddress, "walletAddress");
            Objects.requireNonNull(createdAt, "createdAt");
            Objects.requireNonNull(state, "state");
            Objects.requireNonNull(registration, "registration");
        }

        /** Never a value of the person. */
        @Override
        public String toString() {
            return "UserRow[userId=" + userId + ", state=" + state + "]";
        }
    }

    /**
     * @param age of today, in São Paulo
     * @param cpfMasked empty for who has no CPF; wholly covered when it cannot be read
     */
    record RegisteredPerson(String fullName, String email, String country, int age, Optional<String> cpfMasked) {
        public RegisteredPerson {
            Objects.requireNonNull(fullName, "fullName");
            Objects.requireNonNull(email, "email");
            Objects.requireNonNull(country, "country");
            Objects.requireNonNull(cpfMasked, "cpfMasked");
        }

        /** Never a value of the person. */
        @Override
        public String toString() {
            return "RegisteredPerson[hidden]";
        }
    }
}
