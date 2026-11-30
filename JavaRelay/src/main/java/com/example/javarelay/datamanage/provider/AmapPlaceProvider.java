package com.example.javarelay.datamanage.provider;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.example.javarelay.datamanage.dto.PlaceView;
import com.example.javarelay.datamanage.dto.ReverseView;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Component
public class AmapPlaceProvider {

    @Value("${amap.key:}")
    String key;

    @Value("${amap.place.url:https://restapi.amap.com/v3/assistant/inputtips}")
    String url;

    @Value("${amap.regeo.url:https://restapi.amap.com/v3/geocode/regeo}")
    String regeoUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    private final AtomicBoolean warned = new AtomicBoolean(false);

    public List<PlaceView> search(String keywords, String city, int limit) {

        if (key == null || key.isBlank()) {
            if (warned.compareAndSet(false, true)) {
                log.warn("未配置 amap.key，地点搜索不可用");
            }
            return List.of();
        }

        // 必须构造 URI 再发，直接传 String 会被 RestTemplate 二次编码，
        // 中文关键词到高德就是乱码，返回一堆无关 POI
        URI request = UriComponentsBuilder.fromHttpUrl(url)
                .queryParam("keywords", keywords)
                .queryParam("city", city == null ? "" : city)
                .queryParam("citylimit", "true")
                .queryParam("datatype", "all")
                .queryParam("key", key)
                .build()
                .encode(StandardCharsets.UTF_8)
                .toUri();

        String body;
        try {
            body = restTemplate.getForObject(request, String.class);
        } catch (Exception e) {
            log.error("高德输入提示请求失败 keywords={}", keywords, e);
            return List.of();
        }

        JSONObject json;
        try {
            json = JSON.parseObject(body);
        } catch (Exception e) {
            log.error("高德输入提示解析失败 body={}", body, e);
            return List.of();
        }

        if (json == null || !"1".equals(json.getString("status"))) {
            log.warn("高德输入提示失败 info={} keywords={}",
                    json == null ? null : json.getString("info"), keywords);
            return List.of();
        }

        JSONArray tips = json.getJSONArray("tips");

        if (tips == null || tips.isEmpty()) {
            return List.of();
        }

        List<PlaceView> list = new ArrayList<>(tips.size());

        for (int i = 0; i < tips.size() && list.size() < limit; i++) {
            JSONObject tip = tips.getJSONObject(i);
            if (tip == null) {
                continue;
            }

            // 没有坐标的提示项（纯行政区、公交线之类）直接跳过
            String location = tip.getString("location");
            if (location == null || location.isBlank() || !location.contains(",")) {
                continue;
            }

            String[] parts = location.split(",");
            if (parts.length != 2) {
                continue;
            }

            PlaceView view = new PlaceView();
            view.setName(tip.getString("name"));
            view.setAddress(tip.getString("address"));
            view.setDistrict(tip.getString("district"));
            view.setLng(new BigDecimal(parts[0].trim()));
            view.setLat(new BigDecimal(parts[1].trim()));
            list.add(view);
        }

        return list;
    }

    // 坐标反查城市。Amap 返回「威海市」，这里去掉「市」后缀，
    // 好和服务区表里的「威海」对上
    public ReverseView reverse(String lng, String lat) {

        if (key == null || key.isBlank()) {
            return null;
        }

        URI request = UriComponentsBuilder.fromHttpUrl(regeoUrl)
                .queryParam("location", lng + "," + lat)
                .queryParam("extensions", "base")
                .queryParam("key", key)
                .build()
                .encode(StandardCharsets.UTF_8)
                .toUri();

        String body;
        try {
            body = restTemplate.getForObject(request, String.class);
        } catch (Exception e) {
            log.error("高德逆地理请求失败 lng={} lat={}", lng, lat, e);
            return null;
        }

        JSONObject json = JSON.parseObject(body);

        if (json == null || !"1".equals(json.getString("status"))) {
            return null;
        }

        JSONObject regeocode = json.getJSONObject("regeocode");

        if (regeocode == null) {
            return null;
        }

        JSONObject comp = regeocode.getJSONObject("addressComponent");

        if (comp == null) {
            return null;
        }

        ReverseView view = new ReverseView();
        String city = comp.getString("city");

        // 直辖市 city 为空，退回 province
        if (city == null || city.isBlank()) {
            city = comp.getString("province");
        }

        view.setCity(normalizeCity(city));
        view.setDistrict(comp.getString("district"));
        view.setAddress(regeocode.getString("formatted_address"));
        view.setLng(new BigDecimal(lng));
        view.setLat(new BigDecimal(lat));
        return view;
    }

    // 「威海市」->「威海」
    private String normalizeCity(String city) {

        if (city == null) {
            return null;
        }

        String s = city.trim();

        if (s.endsWith("市") && s.length() > 1) {
            return s.substring(0, s.length() - 1);
        }
        return s;
    }
}
