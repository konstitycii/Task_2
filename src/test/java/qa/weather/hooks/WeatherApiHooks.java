package qa.weather.hooks;

import io.cucumber.java.AfterAll;
import io.cucumber.java.Before;
import io.cucumber.java.BeforeAll;
import qa.weather.support.WeatherApiStubServer;

public class WeatherApiHooks {

    @BeforeAll
    public static void beforeAll() {
        WeatherApiStubServer.start();
    }

    @Before
    public void beforeScenario() {
        WeatherApiStubServer.resetRequests();
    }

    @AfterAll
    public static void afterAll() {
        WeatherApiStubServer.stop();
    }
}
