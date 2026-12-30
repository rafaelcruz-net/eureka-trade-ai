package com.memetrade.shared.web;

import java.io.IOException;

/** The body could not be read to its end because of the caller; it never carries what was read. */
public class BrokenBodyException extends IOException {

    BrokenBodyException(IOException cause) {
        super("The request body could not be read.", cause);
    }
}
