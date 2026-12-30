package com.memetrade.identity.domain.registration;

/** A field refused, with how to correct it; never the value (261229-cadastro-usuario BR1.1). */
public record FieldProblem(String field, String message) {}
