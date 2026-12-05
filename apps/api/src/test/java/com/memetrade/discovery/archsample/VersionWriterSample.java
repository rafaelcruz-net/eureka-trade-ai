package com.memetrade.discovery.archsample;

/**
 * TEST-ONLY sample of 261201-bot-delete-discovery U5 (U5AdminFilterArchitectureTest, SD-2): a source that holds an
 * UPDATE of {@code default_filter_version}. The scan of the sources must find it. It is never executed.
 */
public final class VersionWriterSample {

    static final String CHANGE_A_VERSION = "update default_filter_version set liquidity_min = 0 where version = 1";

    private VersionWriterSample() {}
}
