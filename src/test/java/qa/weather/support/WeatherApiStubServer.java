package qa.weather.support;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.absent;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import java.util.List;

public final class WeatherApiStubServer {

    public static final String VALID_API_KEY = "valid-weather-key";

    private static WireMockServer wireMockServer;

    private WeatherApiStubServer() {
    }

    public static synchronized void start() {
        if (wireMockServer != null && wireMockServer.isRunning()) {
            return;
        }

        wireMockServer = new WireMockServer(WireMockConfiguration.options().dynamicPort());
        wireMockServer.start();
        configureStubs();
    }

    public static synchronized void stop() {
        if (wireMockServer != null) {
            wireMockServer.stop();
        }
    }

    public static String getBaseUrl() {
        ensureRunning();
        return wireMockServer.baseUrl();
    }

    public static void resetRequests() {
        ensureRunning();
        wireMockServer.resetRequests();
    }

    public static void verifyCurrentWeatherWasRequestedFor(List<String> cities) {
        for (String city : cities) {
            wireMockServer.verify(getRequestedFor(urlPathEqualTo("/v1/current.json"))
                    .withQueryParam("key", equalTo(VALID_API_KEY))
                    .withQueryParam("q", equalTo(city)));
        }
    }

    private static void configureStubs() {
        wireMockServer.stubFor(get(urlPathEqualTo("/v1/current.json"))
                .withQueryParam("key", equalTo(VALID_API_KEY))
                .withQueryParam("q", equalTo("London"))
                .willReturn(okJson(ResourceReader.readText("wiremock/responses/current/london.json"))));

        wireMockServer.stubFor(get(urlPathEqualTo("/v1/current.json"))
                .withQueryParam("key", equalTo(VALID_API_KEY))
                .withQueryParam("q", equalTo("Berlin"))
                .willReturn(okJson(ResourceReader.readText("wiremock/responses/current/berlin.json"))));

        wireMockServer.stubFor(get(urlPathEqualTo("/v1/current.json"))
                .withQueryParam("key", equalTo(VALID_API_KEY))
                .withQueryParam("q", equalTo("Tokyo"))
                .willReturn(okJson(ResourceReader.readText("wiremock/responses/current/tokyo.json"))));

        wireMockServer.stubFor(get(urlPathEqualTo("/v1/current.json"))
                .withQueryParam("key", equalTo(VALID_API_KEY))
                .withQueryParam("q", equalTo("Sydney"))
                .willReturn(okJson(ResourceReader.readText("wiremock/responses/current/sydney.json"))));

        wireMockServer.stubFor(get(urlPathEqualTo("/v1/current.json"))
                .withQueryParam("key", absent())
                .withQueryParam("q", equalTo("London"))
                .atPriority(1)
                .willReturn(jsonError(401, ResourceReader.readText("wiremock/responses/errors/api-key-missing.json"))));

        wireMockServer.stubFor(get(urlPathEqualTo("/v1/current.json"))
                .withQueryParam("key", equalTo(VALID_API_KEY))
                .withQueryParam("q", absent())
                .atPriority(2)
                .willReturn(jsonError(400, ResourceReader.readText("wiremock/responses/errors/query-missing.json"))));

        wireMockServer.stubFor(get(urlPathEqualTo("/v1/current.json"))
                .withQueryParam("key", equalTo("invalid-weather-key"))
                .withQueryParam("q", equalTo("London"))
                .atPriority(1)
                .willReturn(jsonError(401, ResourceReader.readText("wiremock/responses/errors/api-key-invalid.json"))));

        wireMockServer.stubFor(get(urlPathEqualTo("/v1/current.json"))
                .withQueryParam("key", equalTo("disabled-weather-key"))
                .withQueryParam("q", equalTo("London"))
                .atPriority(1)
                .willReturn(jsonError(403, ResourceReader.readText("wiremock/responses/errors/api-key-disabled.json"))));

        wireMockServer.stubFor(get(urlPathMatching("/v1/.*"))
                .atPriority(10)
                .willReturn(jsonError(400, ResourceReader.readText("wiremock/responses/errors/invalid-url.json"))));
    }

    private static com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder jsonError(
            int status,
            String body
    ) {
        return aResponse()
                .withStatus(status)
                .withHeader("Content-Type", "application/json")
                .withBody(body);
    }

    private static void ensureRunning() {
        if (wireMockServer == null || !wireMockServer.isRunning()) {
            throw new IllegalStateException("WireMock server is not running");
        }
    }
}
