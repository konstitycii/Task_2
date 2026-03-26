package qa.weather.support;

import com.fasterxml.jackson.databind.JsonNode;
import io.qameta.allure.Allure;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class JsonComparator {

    private static final Logger LOGGER = LoggerFactory.getLogger(JsonComparator.class);

    private JsonComparator() {
    }

    public static List<String> compare(JsonNode expected, JsonNode actual) {
        List<String> differences = new ArrayList<>();
        compareNode("$", expected, actual, differences);
        return differences;
    }

    public static void logComparison(String title, List<String> differences) {
        StringBuilder logBuilder = new StringBuilder();
        logBuilder.append(title).append(System.lineSeparator());

        if (differences.isEmpty()) {
            logBuilder.append("All expected values matched the actual response.")
                    .append(System.lineSeparator());
            LOGGER.info("{}\n{}", title, "All expected values matched the actual response.");
        } else {
            differences.forEach(difference -> {
                logBuilder.append(difference).append(System.lineSeparator());
                LOGGER.warn(difference);
            });
        }

        Allure.addAttachment(title, "text/plain", logBuilder.toString(), ".log");
    }

    private static void compareNode(String path, JsonNode expected, JsonNode actual, List<String> differences) {
        if (expected == null) {
            return;
        }

        if (expected.isObject()) {
            Iterator<Map.Entry<String, JsonNode>> fields = expected.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> field = fields.next();
                JsonNode actualChild = actual != null ? actual.get(field.getKey()) : null;
                compareNode(path + "." + field.getKey(), field.getValue(), actualChild, differences);
            }
            return;
        }

        if (expected.isArray()) {
            if (actual == null || !actual.isArray()) {
                differences.add(format(path, expected, actual));
                return;
            }

            for (int index = 0; index < expected.size(); index++) {
                JsonNode actualItem = actual.size() > index ? actual.get(index) : null;
                compareNode(path + "[" + index + "]", expected.get(index), actualItem, differences);
            }
            return;
        }

        if (actual == null || !expected.equals(actual)) {
            differences.add(format(path, expected, actual));
        } else {
            LOGGER.info("MATCH {} | expected={} | actual={}", path, expected, actual);
        }
    }

    private static String format(String path, JsonNode expected, JsonNode actual) {
        String actualValue = actual == null ? "<missing>" : actual.toString();
        return "MISMATCH " + path + " | expected=" + expected + " | actual=" + actualValue;
    }
}
