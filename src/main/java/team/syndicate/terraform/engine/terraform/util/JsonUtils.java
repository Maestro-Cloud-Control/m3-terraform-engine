package team.syndicate.terraform.engine.terraform.util;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.IOException;

public final class JsonUtils {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private JsonUtils() {
        throw new UnsupportedOperationException("Class is not designed for an instantiation");
    }

    public static <T> T parseJson(String json, TypeReference<T> typeReference) {
        try {
            return OBJECT_MAPPER.readValue(json, typeReference);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e); // todo use smth custom
        }
    }

    public static <T> T parseJson(File file, TypeReference<T> typeReference) {
        try {
            return OBJECT_MAPPER.readValue(file, typeReference);
        } catch (IOException e) {
            throw new RuntimeException(e); // todo use smth custom
        }
    }

    public static String convertToJson(Object data) {
        try {
            return OBJECT_MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(data);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e); // todo use smth custom
        }
    }
}
