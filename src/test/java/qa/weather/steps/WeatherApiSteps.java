package qa.weather.steps;

import com.fasterxml.jackson.databind.JsonNode;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.qameta.allure.Allure;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.junit.jupiter.api.Assertions;
import qa.weather.service.WeatherGatewayClient;
import qa.weather.support.JsonComparator;
import qa.weather.support.ResourceReader;
import qa.weather.support.WeatherApiStubServer;
import retrofit2.Response;

public class WeatherApiSteps {

    private final WeatherGatewayClient weatherGatewayClient =
            new WeatherGatewayClient(WeatherApiStubServer.getBaseUrl());
    private final Map<String, JsonNode> cityResponses = new LinkedHashMap<>();
    private final Map<String, JsonNode> errorBodies = new LinkedHashMap<>();
    private final Map<String, Integer> errorStatusCodes = new LinkedHashMap<>();

    @Given("сервис погоды эмулирован через WireMock")
    public void theWeatherApiIsStubbedWithWireMock() {
        Allure.step("Сервис погоды эмулируется через WireMock: " + WeatherApiStubServer.getBaseUrl());
    }

    @When("я запрашиваю текущую погоду для выбранных городов")
    public void iRequestCurrentWeatherForCities(DataTable dataTable) {
        List<String> cities = dataTable.asList();
        for (String city : cities) {
            JsonNode response = weatherGatewayClient.getCurrentWeather(city);
            cityResponses.put(city, response);
            Allure.addAttachment(
                    "Ответ для города " + city,
                    "application/json",
                    response.toPrettyString(),
                    ".json"
            );
        }

        WeatherApiStubServer.verifyCurrentWeatherWasRequestedFor(cities);
    }

    @Then("данные о текущей погоде по этим городам должны совпадать с ожидаемыми")
    public void theCurrentWeatherResponsesShouldMatchExpectedData() {
        JsonNode expectedDataset = ResourceReader.readJson("expected/current-weather.json");
        StringBuilder failureMessage = new StringBuilder();

        for (Map.Entry<String, JsonNode> entry : cityResponses.entrySet()) {
            String city = entry.getKey();
            JsonNode actual = entry.getValue();

            JsonNode expected = expectedDataset.get(city);
            List<String> differences = JsonComparator.compare(expected, actual);
            JsonComparator.logComparison("Сравнение данных для города " + city, differences);

            if (!differences.isEmpty()) {
                failureMessage.append(city)
                        .append(System.lineSeparator())
                        .append(String.join(System.lineSeparator(), differences))
                        .append(System.lineSeparator());
            }
        }

        Assertions.assertTrue(
                failureMessage.length() == 0,
                "Обнаружены расхождения в данных о текущей погоде:\n" + failureMessage
        );
    }

    @When("я отправляю запросы, которые должны вернуть ошибки")
    public void iRequestErrorCases(DataTable dataTable) {
        List<Map<String, String>> rows = dataTable.asMaps();

        for (Map<String, String> row : rows) {
            String caseName = row.get("case");
            String path = row.get("path");
            Map<String, String> queryParams = new LinkedHashMap<>();
            String key = valueOrEmpty(row, "key");
            String query = valueOrEmpty(row, "q");

            if (!key.isBlank()) {
                queryParams.put("key", key);
            }
            if (!query.isBlank()) {
                queryParams.put("q", query);
            }

            Response<JsonNode> response = requestErrorResponse(path, queryParams);
            JsonNode responseBody = response.isSuccessful() ? response.body() : weatherGatewayClient.getErrorBody(response);
            errorBodies.put(caseName, responseBody);
            errorStatusCodes.put(caseName, response.code());
            Allure.addAttachment(
                    "Ответ для сценария " + caseName,
                    "application/json",
                    responseBody == null ? "" : responseBody.toPrettyString(),
                    ".json"
            );
        }
    }

    @Then("полученные ошибки должны совпадать с ожидаемыми")
    public void theErrorResponsesShouldMatchExpectedData() {
        JsonNode expectedDataset = ResourceReader.readJson("expected/errors.json");
        StringBuilder failureMessage = new StringBuilder();

        for (Map.Entry<String, JsonNode> entry : errorBodies.entrySet()) {
            String caseName = entry.getKey();
            JsonNode expected = expectedDataset.get(caseName);
            JsonNode actual = entry.getValue();
            List<String> differences = JsonComparator.compare(expected.get("body"), actual);

            if (!Objects.equals(errorStatusCodes.get(caseName), expected.get("status").asInt())) {
                differences.add(
                        "MISMATCH $.status | expected=" + expected.get("status").asInt()
                                + " | actual=" + errorStatusCodes.get(caseName)
                );
            }

            JsonComparator.logComparison("Сравнение ошибки для сценария " + caseName, differences);

            if (!differences.isEmpty()) {
                failureMessage.append(caseName)
                        .append(System.lineSeparator())
                        .append(String.join(System.lineSeparator(), differences))
                        .append(System.lineSeparator());
            }
        }

        Assertions.assertTrue(
                failureMessage.length() == 0,
                "Обнаружены расхождения в ответах с ошибками:\n" + failureMessage
        );
    }

    private String valueOrEmpty(Map<String, String> row, String key) {
        return Objects.toString(row.get(key), "");
    }

    private Response<JsonNode> requestErrorResponse(String path, Map<String, String> queryParams) {
        if ("/v1/current.json".equals(path)) {
            return weatherGatewayClient.getCurrentWeatherResponse(queryParams.get("key"), queryParams.get("q"));
        }
        return weatherGatewayClient.getByPath(path, queryParams);
    }
}
