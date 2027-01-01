package com.memetrade.shared.web;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import java.io.IOException;

/**
 * A number that must come as a whole number: the mapper would take a text or cut a fraction in silence
 * (261229-cadastro-usuario U6). The failure never carries what was sent.
 */
public class StrictInteger extends StdDeserializer<Integer> {

    private static final long serialVersionUID = 1L;

    public StrictInteger() {
        super(Integer.class);
    }

    @Override
    public Integer deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        if (!parser.hasToken(JsonToken.VALUE_NUMBER_INT) || parser.getNumberType() != JsonParser.NumberType.INT) {
            throw MismatchedInputException.from(parser, Integer.class, "Must be a whole number.");
        }
        return parser.getIntValue();
    }
}
