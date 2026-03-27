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

import static qa.weather.support.WeatherApiStubServer.VALID_API_KEY;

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

    @When("я отправляю запрос без API-ключа")
    public void iRequestWithoutApiKey() {
        saveErrorCase("missing-api-key", weatherGatewayClient.getCurrentWeatherResponse(null, "London"));
    }

    @When("я отправляю запрос без параметра q")
    public void iRequestWithoutQueryParam() {
        saveErrorCase("missing-query", weatherGatewayClient.getCurrentWeatherResponse(VALID_API_KEY, null));
    }

    @When("я отправляю запрос с невалидным API-ключом")
    public void iRequestWithInvalidApiKey() {
        saveErrorCase("invalid-api-key", weatherGatewayClient.getCurrentWeatherResponse("invalid-weather-key", "London"));
    }

    @When("я отправляю запрос на невалидный URL")
    public void iRequestInvalidUrl() {
        Map<String, String> queryParams = new LinkedHashMap<>();
        queryParams.put("key", VALID_API_KEY);
        queryParams.put("q", "London");
        saveErrorCase("invalid-url", weatherGatewayClient.getByPath("/v1/invalid.json", queryParams));
    }

    @Then("ошибка {string} должна совпадать с ожидаемыми данными")
    public void theErrorResponseShouldMatchExpectedData(String caseName) {
        JsonNode expectedDataset = ResourceReader.readJson("expected/errors.json");
        JsonNode expected = expectedDataset.get(caseName);
        JsonNode actual = errorBodies.get(caseName);
        List<String> differences = JsonComparator.compare(expected.get("body"), actual);

        if (!Objects.equals(errorStatusCodes.get(caseName), expected.get("status").asInt())) {
            differences.add(
                    "MISMATCH $.status | expected=" + expected.get("status").asInt()
                            + " | actual=" + errorStatusCodes.get(caseName)
            );
        }

        JsonComparator.logComparison("Сравнение ошибки для сценария " + caseName, differences);
        Assertions.assertTrue(
                differences.isEmpty(),
                "Обнаружены расхождения в ответе ошибки для сценария " + caseName + ":\n"
                        + String.join(System.lineSeparator(), differences)
        );
    }

    private void saveErrorCase(String caseName, Response<JsonNode> response) {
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
