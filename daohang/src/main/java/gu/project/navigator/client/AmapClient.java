package gu.project.navigator.client;


import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import gu.project.navigator.config.AmapProperties;
import gu.project.navigator.exception.ErrorCode;
import gu.project.navigator.exception.NavigatorException;
import gu.project.navigator.response.GeoResponse;
import gu.project.navigator.response.CarRouteResponse;
import gu.project.navigator.response.UnifiedRouteResponse;
import io.micrometer.common.lang.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;


@Component
public class AmapClient {
    private static final Logger log = LoggerFactory.getLogger(AmapClient.class);
    private final RestTemplate restTemplate;
    private final AmapProperties props;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private static final ObjectMapper MAPPER = new ObjectMapper();
    public AmapClient(RestTemplate restTemplate, AmapProperties props, ObjectMapper objectMapper, StringRedisTemplate redis) {
        this.restTemplate = restTemplate;
        this.props = props;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_2)
                .build();
    }

    public GeoResponse geocode(String address) {
        return geocode(address, null);
    }

    /** 地理编码（可选 city 限定） */

    public GeoResponse geocode(String address, @Nullable String city) {
        String base = props.baseUrl() == null ? "" : props.baseUrl().trim();
        String key  = props.key() == null ? "" : props.key().trim();
        String addr = address == null ? "" : address.trim();

        // ✅ 用 UriComponentsBuilder 自动处理编码与转义
        UriComponentsBuilder ub = UriComponentsBuilder
                .fromUriString(base + "/geocode/geo")
                .queryParam("address", addr)
                .queryParam("output", "JSON")
                .queryParam("key", key);
        if (city != null && !city.isBlank()) {
            ub.queryParam("city", city.trim());
        }
        URI uri = URI.create(ub.toUriString());

        HttpRequest req = HttpRequest.newBuilder()
                .uri(uri)
                .GET()
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
                .header("Accept", "application/json")
                .build();

        try {
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            log.debug("Content-Type: {}", resp.headers().firstValue("Content-Type").orElse("?"));
            log.debug("Geocode Raw JSON: {}", resp.body());
            GeoResponse result = objectMapper.readValue(resp.body(), GeoResponse.class);
            log.debug("Geocode Parsed Response: {}", result);
            return result;
        } catch (IOException | InterruptedException e) {
            throw new NavigatorException(ErrorCode.GEOCODE_FAIL);
        }
    }



    public CarRouteResponse drivingRoute(String origin, String destination) {
        String url = buildDrivingUrl(origin, destination);
        return restTemplate.getForObject(url, CarRouteResponse.class);
    }

    /** 驾车路线（原始 JSON） */
    public JsonNode drivingRouteRaw(String origin, String destination) {
        String url = props.baseUrl().trim() + "/direction/driving?origin={o}&destination={d}&output=JSON&key={k}";
        String json = restTemplate.getForObject(url, String.class, origin, destination, props.key().trim()); // ✅
        return readTree(json);
    }

    /** 步行路线（对象） */
    public UnifiedRouteResponse walkingRoute(String origin, String destination) {
        String url = buildWalkingUrl(origin, destination);
        return restTemplate.getForObject(url, UnifiedRouteResponse.class);
    }

    /** 步行路线（原始 JSON） */
    public JsonNode walkingRouteRaw(String origin, String destination) {
        String url = props.baseUrl().trim() + "/direction/walking?origin={o}&destination={d}&output=JSON&key={k}";
        String json = restTemplate.getForObject(url, String.class, origin, destination, props.key().trim()); // ✅
        return readTree(json);
    }

    /** 市内公交（对象） */
    public UnifiedRouteResponse transitRoute(String origin, String destination, String city) {
        String url = buildTransitUrl(origin, destination, city, null);
        return restTemplate.getForObject(url, UnifiedRouteResponse.class);
    }

    /** 市内公交（原始 JSON） */
    public JsonNode transitRouteRaw(String origin, String destination, String city) {
        String url = props.baseUrl().trim() + "/direction/transit/integrated?origin={o}&destination={d}&city={c}&output=JSON&key={k}";
        String json = restTemplate.getForObject(url, String.class, origin, destination, city, props.key().trim()); // ✅
        return readTree(json);
    }

    /** 跨城公交（对象） */
    public UnifiedRouteResponse transitRouteCrossCity(String origin, String destination, String city, String cityd) {
        String url = buildTransitUrl(origin, destination, city, cityd);
        return restTemplate.getForObject(url, UnifiedRouteResponse.class);
    }

    /** 跨城公交（原始 JSON） */
    public JsonNode transitRouteCrossCityRaw(String origin, String destination, String city, String cityd) {
        String url = buildTransitUrl(origin, destination, city, cityd);
        String json = restTemplate.getForObject(url, String.class);
        return readTree(json);
    }

    // ======== URL 构建方法 ========

    private String buildDrivingUrl(String origin, String destination) {
        return UriComponentsBuilder
                .fromUriString(props.baseUrl() + "/direction/driving")
                .queryParam("origin", origin)
                .queryParam("destination", destination)
                .queryParam("output", "JSON")
                .queryParam("key", props.key().trim())
                .toUriString();
    }

    private String buildWalkingUrl(String origin, String destination) {
        return UriComponentsBuilder
                .fromUriString(props.baseUrl() + "/direction/walking")
                .queryParam("origin", origin)
                .queryParam("destination", destination)
                .queryParam("output", "JSON")
                .queryParam("key", props.key().trim())
                .toUriString();
    }

    private String buildTransitUrl(String origin, String destination, String city, String cityd) {
        UriComponentsBuilder builder = UriComponentsBuilder
                .fromUriString(props.baseUrl() + "/direction/transit/integrated")
                .queryParam("origin", origin)
                .queryParam("destination", destination)
                .queryParam("city", city)
                .queryParam("output", "JSON")
                .queryParam("key", props.key().trim());
        if (cityd != null) {
            builder.queryParam("cityd", cityd);
        }
        return builder.toUriString();
    }

    private JsonNode readTree(String json) {
        try {
            return MAPPER.readTree(json);
        } catch (Exception e) {
            throw new NavigatorException(ErrorCode.INTERNAL_ERROR, "解析高德响应失败: " + e.getMessage());
        }
    }

}

