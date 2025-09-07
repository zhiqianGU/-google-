package gu.project.navigator.service;



import com.fasterxml.jackson.databind.JsonNode;
import gu.project.navigator.client.AmapClient;
import gu.project.navigator.dto.RouteSummary;
import gu.project.navigator.exception.ErrorCode;
import gu.project.navigator.exception.NavigatorException;
import gu.project.navigator.response.GeoResponse;
import gu.project.navigator.response.CarRouteResponse;
import gu.project.navigator.response.UnifiedRouteResponse;
import io.micrometer.common.lang.Nullable;
import lombok.Getter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.io.IOException;

@Service
public class MapService {
    private static final Logger log = LoggerFactory.getLogger(MapService.class);
    private final AmapClient amap;
    @Getter
    private final CacheManager cacheManager;

    public MapService(AmapClient amap, CacheManager cacheManager) {
        this.amap = amap;
        this.cacheManager = cacheManager;
    }

    private static String norm(String s) {
        return (s == null) ? "" : s.trim().toLowerCase();
    }

    @Cacheable(
            cacheNames = "geocode",
            key = "T(java.lang.String).format('%s|%s', ((#address?:'')?.trim()?.toLowerCase()), ((#city?:'')?.trim()?.toLowerCase()))",
            unless = "#result == null"
    )
    public GeoResponse geocode(String address, @Nullable String city) {
        GeoResponse resp = amap.geocode(address, city);
        if (resp == null || !"1".equals(resp.status())) {
            throw new NavigatorException(
                    ErrorCode.GEOCODE_FAIL,
                    "高德地理编码失败: infocode=" + (resp != null ? resp.infocode() : "null")
            );
        }
        return resp;
    }

    @Cacheable(
            cacheNames = "geocode",
            key = "T(java.lang.String).format('%s|', ((#address?:'')?.trim()?.toLowerCase()))",
            unless = "#result == null"
    )
    public GeoResponse geocode(String address) {
        return geocode(address, null);
    }

    @Cacheable(cacheNames = "car_route", key = "#origin + ':' + #destination")
    public CarRouteResponse car_route(String origin, String destination) {
        CarRouteResponse resp = amap.drivingRoute(origin, destination);
        if (!"1".equals(resp.status()) || resp.route() == null) {
            throw new NavigatorException(
                    ErrorCode.ROUTE_FAIL,
                    "高德路线规划失败: infocode=" + resp.infocode() + ", info=" + resp.info()
            );
        }
        return resp;
    }

    @Cacheable(cacheNames = "walk_route", key = "#origin + ':' + #destination")
    public UnifiedRouteResponse walk_route(String origin, String destination) {
        UnifiedRouteResponse resp = amap.walkingRoute(origin, destination);
        if (!"1".equals(resp.status())
                || resp.route() == null
                || !resp.route().hasPaths()) {
            throw new NavigatorException(
                    ErrorCode.ROUTE_FAIL,
                    "高德步行规划失败: infocode=" + resp.infocode() + ", info=" + resp.info()
            );
        }
        return resp;
    }

    // === 公交换乘（市内）===  city 必填
    @Cacheable(cacheNames = "transit_route", key = "#origin + ':' + #destination + ':' + #city")
    public UnifiedRouteResponse transit_route(String origin, String destination, String city) {
        UnifiedRouteResponse resp = amap.transitRoute(origin, destination, city);
        if (!"1".equals(resp.status())
                || resp.route() == null
                || !resp.route().hasTransits()) {
            throw new NavigatorException(
                    ErrorCode.ROUTE_FAIL,
                    "高德公交规划失败(市内): infocode=" + resp.infocode() + ", info=" + resp.info()
            );
        }
        return resp;
    }

    // === 公交换乘（跨城）===  city / cityd 必填
    @Cacheable(cacheNames = "transit_route", key = "#origin + ':' + #destination + ':' + #city + ':' + #cityd")
    public UnifiedRouteResponse transit_route_cross_city(String origin, String destination, String city, String cityd) {
        UnifiedRouteResponse resp = amap.transitRouteCrossCity(origin, destination, city, cityd);
        if (!"1".equals(resp.status())
                || resp.route() == null
                || !resp.route().hasTransits()) {
            throw new NavigatorException(
                    ErrorCode.ROUTE_FAIL,
                    "高德公交规划失败(跨城): infocode=" + resp.infocode() + ", info=" + resp.info()
            );
        }
        return resp;
    }

    @Cacheable(cacheNames = "walk_summary", key = "#origin + ':' + #destination", unless = "#result == null")
    public RouteSummary walk_summary(String origin, String destination) {
        try {
            JsonNode root = amap.walkingRouteRaw(origin, destination);
            if (root == null || !"1".equals(text(root, "status"))) return null;
            JsonNode path0 = root.path("route").path("paths").path(0);
            return new RouteSummary(text(path0, "distance"), text(path0, "duration"));
        } catch (Exception e) {
            log.warn("walk_summary failed", e);
            return null;
        }
    }

    // ——— 驾车摘要 ———
    @Cacheable(cacheNames = "car_summary", key = "#origin + ':' + #destination", unless = "#result == null")
    public RouteSummary car_summary(String origin, String destination) {
        try {
            JsonNode root = amap.drivingRouteRaw(origin, destination);
            if (root == null || !"1".equals(text(root, "status"))) return null;
            JsonNode path0 = root.path("route").path("paths").path(0);
            return new RouteSummary(text(path0, "distance"), text(path0, "duration"));
        } catch (Exception e) {
            log.warn("car_summary failed", e);
            return null;
        }
    }

    // ——— 市内公交摘要 ———
    @Cacheable(cacheNames = "transit_summary", key = "#origin + ':' + #destination + ':' + #city", unless = "#result == null")
    public RouteSummary transit_summary(String origin, String destination, String city) {
        try {
            JsonNode root = amap.transitRouteRaw(origin, destination, city);
            if (root == null || !"1".equals(text(root, "status"))) return null;
            JsonNode trans0 = root.path("route").path("transits").path(0);
            // 公交换乘总时长可直接读 transits[0].duration；距离可取 route.distance（总距离）
            String duration = text(trans0, "duration");
            String distance = text(root.path("route"), "distance");
            return new RouteSummary(distance, duration);
        } catch (Exception e) {
            log.warn("transit_summary failed", e);
            return null;
        }
    }

    private static String text(JsonNode node, String field) {
        JsonNode n = node.get(field);
        return (n == null || n.isNull()) ? null : n.asText();
    }
}
