package com.memetrade.administration.web;

import com.memetrade.identity.api.RegistrationCorrections.WrongField;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.shared.error.FieldViolation;
import java.util.List;
import java.util.Map;

/** The refusals of the routes of the people (261229-cadastro-usuario U6, C6). No text repeats what was sent. */
final class AdminUserErrors {

    private AdminUserErrors() {}

    /** One body for every case: which of them it was is never told. */
    static ApiException notFound() {
        return new ApiException(ErrorCode.NOT_FOUND, "Resource not found.");
    }

    static ApiException invalidBody() {
        return ApiException.validation("body", "Request body must be a JSON object with only the expected fields.");
    }

    static ApiException tooLarge() {
        return ApiException.validation("body", "Request body is too large.");
    }

    static ApiException changed() {
        return new ApiException(ErrorCode.REGISTRATION_CHANGED, "The registration changed; read it again.");
    }

    static ApiException underage() {
        return new ApiException(ErrorCode.UNDERAGE, "The minimum age is 18 years.");
    }

    static ApiException cpfAlreadyRegistered() {
        return new ApiException(ErrorCode.CPF_ALREADY_REGISTERED, "The CPF has another account.");
    }

    static ApiException invalidFields(List<WrongField> fields) {
        return new ApiException(
                ErrorCode.UNPROCESSABLE_FIELDS,
                "Some fields of the correction are not valid.",
                fields.stream()
                        .map(field -> new FieldViolation(field.field(), field.message()))
                        .toList(),
                null,
                Map.of());
    }

    static ApiException administratorAccount() {
        return new ApiException(
                ErrorCode.ADMIN_ACCOUNT_NOT_BLOCKABLE, "The account of an administrator cannot be blocked.");
    }

    static ApiException invalidReason(String message) {
        return new ApiException(
                ErrorCode.UNPROCESSABLE_FIELDS,
                "The reason is not valid.",
                List.of(new FieldViolation("reason", message)),
                null,
                Map.of());
    }

    static ApiException unavailable() {
        return new ApiException(ErrorCode.SERVICE_UNAVAILABLE, "The operation could not be completed; try again.");
    }
}
