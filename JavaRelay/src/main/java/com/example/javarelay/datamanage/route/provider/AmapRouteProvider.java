package com.example.javarelay.datamanage.route.provider;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.example.javarelay.datamanage.route.entity.Route;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Component
public class AmapRouteProvider implements RouteProvider {

    @Value("${amap.key:}")
    String key;

    @Value("${amap.route.url:https://restapi.amap.com/v3/direction/driving}")
    String url;

    private final RestTemplate restTemplate = new RestTemplate();

    private final AtomicBoolean warned = new AtomicBoolean(false);

    @Override
    public Route fetch(BigDecimal startLng, BigDecimal startLat, BigDecimal endLng, BigDecimal endLat) {

        if (key == null || key.isBlank()) {
            if (warned.compareAndSet(false, true)) {
                log.warn("未配置 amap.key，寻路不可用（不会用直线距离兜底）");
            }
            return null;
        }

        String request = url
                + "?origin=" + startLng + "," + startLat
                + "&destination=" + endLng + "," + endLat
                + "&extensions=base&strategy=0"
                + "&key=" + key;

        String body;
        try {
            body = restTemplate.getForObject(request, String.class);
        } catch (Exception e) {
            log.error("高德寻路请求失败 origin={},{} destination={},{}", startLng, startLat, endLng, endLat, e);
            return null;
        }

        JSONObject json;
        try {
            json = JSON.parseObject(body);
        } catch (Exception e) {
            log.error("高德寻路响应解析失败 body={}", body, e);
            return null;
        }

        if (json == null || !"1".equals(json.getString("status"))) {
            log.warn("高德寻路失败 info={} body={}", json == null ? null : json.getString("info"), body);
            return null;
        }

        JSONObject routeJson = json.getJSONObject("route");
        JSONArray paths = routeJson == null ? null : routeJson.getJSONArray("paths");

        if (paths == null || paths.isEmpty()) {
            log.warn("高德没有返回路线 origin={},{} destination={},{}", startLng, startLat, endLng, endLat);
            return null;
        }

        JSONObject path = paths.getJSONObject(0);

        long meters = path.getLongValue("distance");
        long seconds = path.getLongValue("duration");

        if (meters <= 0 || seconds <= 0) {
            log.warn("高德返回的路线数值异常 distance={} duration={}", meters, seconds);
            return null;
        }

        Route route = new Route();
        route.setStartLng(startLng);
        route.setStartLat(startLat);
        route.setEndLng(endLng);
        route.setEndLat(endLat);
        route.setDistanceKm(BigDecimal.valueOf(meters)
                .divide(BigDecimal.valueOf(1000), 2, RoundingMode.HALF_UP));
        route.setDurationMin((int) Math.max(1, seconds / 60));
        route.setPolyline(polyline(path));
        route.setSource("amap");

        return route;
    }

    // 分段 polyline 拼成一条
    private String polyline(JSONObject path) {

        JSONArray steps = path.getJSONArray("steps");

        if (steps == null || steps.isEmpty()) {
            return null;
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < steps.size(); i++) {
            String segment = steps.getJSONObject(i).getString("polyline");
            if (segment == null || segment.isBlank()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(';');
            }
            sb.append(segment);
        }
        return sb.length() == 0 ? null : sb.toString();
    }
}