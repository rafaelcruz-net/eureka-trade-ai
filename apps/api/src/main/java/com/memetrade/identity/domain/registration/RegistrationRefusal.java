package com.memetrade.identity.domain.registration;

/** Why the registration of an existing account was refused, as stored (261229-cadastro-usuario U4, BR2.1, BR2.2). */
public enum RegistrationRefusal {
    UNDERAGE,
    CPF_IN_USE
}
