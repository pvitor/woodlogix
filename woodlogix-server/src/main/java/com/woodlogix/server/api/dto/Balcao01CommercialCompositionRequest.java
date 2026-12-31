package com.woodlogix.server.api.dto;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.ObjectCodec;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;

import java.io.IOException;
import java.util.Set;

@JsonDeserialize(using = Balcao01CommercialCompositionRequest.Deserializer.class)
public record Balcao01CommercialCompositionRequest(
        String mdf18MaterialId,
        String mdf6MaterialId) {

    public static final class Deserializer
            extends StdDeserializer<Balcao01CommercialCompositionRequest> {
        private static final Set<String> FIELDS =
                Set.of("mdf18MaterialId", "mdf6MaterialId");

        public Deserializer() {
            super(Balcao01CommercialCompositionRequest.class);
        }

        @Override
        public Balcao01CommercialCompositionRequest deserialize(
                JsonParser parser, DeserializationContext context) throws IOException {
            ObjectCodec codec = parser.getCodec();
            JsonNode object = codec.readTree(parser);
            if (!object.isObject()) {
                throw JsonMappingException.from(parser, "Invalid request");
            }
            if (parser.nextToken() != null) {
                throw JsonMappingException.from(parser, "Invalid request");
            }
            var names = object.fieldNames();
            while (names.hasNext()) {
                if (!FIELDS.contains(names.next())) {
                    throw JsonMappingException.from(parser, "Invalid request");
                }
            }
            return new Balcao01CommercialCompositionRequest(
                    text(object.get("mdf18MaterialId"), parser),
                    text(object.get("mdf6MaterialId"), parser));
        }

        private static String text(JsonNode value, JsonParser parser)
                throws JsonMappingException {
            if (value == null || value.isNull()) {
                return null;
            }
            if (!value.isTextual()) {
                throw JsonMappingException.from(parser, "Invalid request");
            }
            return value.textValue();
        }
    }
}
