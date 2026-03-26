package qa.weather.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.qameta.allure.Step;
import java.io.IOException;
import java.util.Map;
import okhttp3.OkHttpClient;
import okhttp3.ResponseBody;
import qa.weather.api.WeatherGatewayApi;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.jackson.JacksonConverterFactory;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static qa.weather.support.WeatherApiStubServer.VALID_API_KEY;

public class WeatherGatewayClient {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final WeatherGatewayApi weatherGatewayApi;

    public WeatherGatewayClient(String baseUrl) {
        OkHttpClient client = new OkHttpClient.Builder().build();
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(normalizeBaseUrl(baseUrl))
                .addConverterFactory(JacksonConverterFactory.create())
                .client(client)
                .build();
        this.weatherGatewayApi = retrofit.create(WeatherGatewayApi.class);
    }

    @Step("Отправка запроса на получение текущей погоды для города {city}")
    public JsonNode getCurrentWeather(String city) {
        Response<JsonNode> response = getCurrentWeatherResponse(VALID_API_KEY, city);
        if (!response.isSuccessful()) {
            throw new AssertionError(buildErrorMessage("getCurrentWeather", response));
        }

        assertNotNull(response.body(), "Тело ответа getCurrentWeather не должно быть null. Код ответа: " + response.code());
        return response.body();
    }

    @Step("Отправка запроса current weather с параметрами key={apiKey}, q={city}")
    public Response<JsonNode> getCurrentWeatherResponse(String apiKey, String city) {
        try {
            return weatherGatewayApi.getCurrentWeather(apiKey, city).execute();
        } catch (IOException exception) {
            throw new AssertionError(
                    "Ошибка при выполнении запроса getCurrentWeatherResponse: " + exception.getMessage(),
                    exception
            );
        }
    }

    @Step("Отправка запроса по пути {path}")
    public Response<JsonNode> getByPath(String path, Map<String, String> queryParams) {
        try {
            return weatherGatewayApi.getByPath(path, queryParams).execute();
        } catch (IOException exception) {
            throw new AssertionError("Ошибка при выполнении запроса getByPath: " + exception.getMessage(), exception);
        }
    }

    @Step("Получение ErrorBody из ответа")
    public JsonNode getErrorBody(Response<?> response) {
        if (response.isSuccessful()) {
            throw new AssertionError("Ответ успешен, ErrorBody отсутствует. Код: " + response.code());
        }

        ResponseBody errorBody = response.errorBody();
        if (errorBody == null) {
            throw new AssertionError("ErrorBody отсутствует в ответе. Код: " + response.code());
        }

        try {
            String errorBodyString = errorBody.string();
            if (errorBodyString == null || errorBodyString.trim().isEmpty()) {
                return null;
            }
            return OBJECT_MAPPER.readTree(errorBodyString);
        } catch (IOException exception) {
            throw new AssertionError("Ошибка при чтении ErrorBody: " + exception.getMessage(), exception);
        }
    }

    private String buildErrorMessage(String actionName, Response<?> response) {
        String requestUrl = response.raw().request().url().toString();
        return "Запрос " + actionName + " завершился с ошибкой. "
                + "URL: " + requestUrl + ", "
                + "Код: " + response.code() + ", "
                + "Сообщение: " + response.message();
    }

    private String normalizeBaseUrl(String baseUrl) {
        return baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
    }
}
