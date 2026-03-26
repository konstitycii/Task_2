package qa.weather.api;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;
import retrofit2.http.QueryMap;
import retrofit2.http.Url;

public interface WeatherGatewayApi {

    @GET("/v1/current.json")
    Call<JsonNode> getCurrentWeather(
            @Query("key") String apiKey,
            @Query("q") String city
    );

    @GET
    Call<JsonNode> getByPath(
            @Url String path,
            @QueryMap(encoded = true) Map<String, String> queryParams
    );
}
