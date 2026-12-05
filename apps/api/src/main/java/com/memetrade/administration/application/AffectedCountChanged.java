package com.memetrade.administration.application;

/**
 * 261201-bot-delete-discovery U5 (BR2.3): a version that loosens the default filter came without the count of the
 * affected bots, or with another one than the count read now. Nothing was written; the route answers
 * {@code 409 AFFECTED_COUNT_CHANGED} with the recounted {@code paper} and {@code real}, never summed.
 */
public class AffectedCountChanged extends RuntimeException {

    private final int paper;
    private final int real;
    private final int currentVersion;

    public AffectedCountChanged(int paper, int real, int currentVersion) {
        super("The count of the affected bots changed", null, false, false);
        this.paper = paper;
        this.real = real;
        this.currentVersion = currentVersion;
    }

    public int paper() {
        return paper;
    }

    public int real() {
        return real;
    }

    public int currentVersion() {
        return currentVersion;
    }
}
