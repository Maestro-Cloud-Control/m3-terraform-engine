package team.syndicate.terraform.engine.utils;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.joda.JodaModule;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;

public final class JsonUtils {

    public static final ObjectMapper OBJECT_MAPPER = new ObjectMapper()
            .configure(JsonGenerator.Feature.WRITE_BIGDECIMAL_AS_PLAIN, true)
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
            .configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false)
            .configure(DeserializationFeature.FAIL_ON_MISSING_EXTERNAL_TYPE_ID_PROPERTY, false)
            .configure(DeserializationFeature.READ_UNKNOWN_ENUM_VALUES_AS_NULL, true)
            .disable(SerializationFeature.INDENT_OUTPUT)
            .registerModule(new JodaModule());

    private JsonUtils() {
        throw new UnsupportedOperationException("Class is not designed for an instantiation");
    }

    public static <T> T parseJson(String json, Class<T> desiredClass) {
        return Optional.ofNullable(json).map(input -> parseNonNullableJson(json, desiredClass))
                .orElse(null);
    }

    public static <T> T parseJson(InputStream stream, Class<T> desiredClass) {
        return Optional.ofNullable(stream).map(input -> parseNonNullableJson(stream, desiredClass))
                .orElse(null);
    }

    private static <T> T parseNonNullableJson(String json, Class<T> desiredClass) {
        try {
            return OBJECT_MAPPER.readValue(json, desiredClass);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to parse JSON", e); //todo: throw custom exception
        }
    }

    private static <T> T parseNonNullableJson(InputStream stream, Class<T> desiredClass) {
        try {
            return OBJECT_MAPPER.readValue(stream, desiredClass);
        } catch (IOException e) {
            throw new RuntimeException("Failed to parse JSON", e); //todo: throw custom exception
        }
    }

    public static String convertToJson(Object object) {
        try {
            return OBJECT_MAPPER.writeValueAsString(object);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to convert object to JSON", e); //todo: throw custom exception
        }
    }
}
