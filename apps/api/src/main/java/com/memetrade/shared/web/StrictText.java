package com.memetrade.shared.web;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import java.io.IOException;

/**
 * Text that must come as text: the mapper would turn a number or a boolean into a string in silence, and the
 * registration refuses the wrong type (261229-cadastro-usuario BR1.1). The failure never carries what was sent.
 */
public class StrictText extends StdDeserializer<String> {

    private static final long serialVersionUID = 1L;

    public StrictText() {
        super(String.class);
    }

    @Override
    public String deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        if (!parser.hasToken(JsonToken.VALUE_STRING)) {
            throw MismatchedInputException.from(parser, String.class, "Must be a text.");
        }
        return parser.getText();
    }
}
