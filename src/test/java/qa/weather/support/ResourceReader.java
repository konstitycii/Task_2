package qa.weather.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public final class ResourceReader {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private ResourceReader() {
    }

    public static String readText(String resourcePath) {
        try (InputStream inputStream = getResourceAsStream(resourcePath)) {
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to read resource: " + resourcePath, exception);
        }
    }

    public static JsonNode readJson(String resourcePath) {
        try (InputStream inputStream = getResourceAsStream(resourcePath)) {
            return OBJECT_MAPPER.readTree(inputStream);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to parse JSON resource: " + resourcePath, exception);
        }
    }

    public static JsonNode readJsonFromString(String content) {
        try {
            return OBJECT_MAPPER.readTree(content);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to parse JSON content", exception);
        }
    }

    public static String prettifyJson(String content) {
        try {
            JsonNode jsonNode = OBJECT_MAPPER.readTree(content);
            return OBJECT_MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(jsonNode);
        } catch (IOException exception) {
            return content;
        }
    }

    private static InputStream getResourceAsStream(String resourcePath) {
        InputStream inputStream = ResourceReader.class.getClassLoader().getResourceAsStream(resourcePath);
        if (inputStream == null) {
            throw new IllegalStateException("Resource not found: " + resourcePath);
        }
        return inputStream;
    }
}
