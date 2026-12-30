package com.memetrade.privacy.domain.request;

/** What stays where a person had written something in a request, once the account is deleted (BR5.3, BR5.4). */
public final class ErasedText {

    /** Fits every limit of {@code data_subject_request}, the shortest one being the contact. */
    public static final String PHRASE = "Texto apagado com a exclusão da conta.";

    private ErasedText() {}
}
