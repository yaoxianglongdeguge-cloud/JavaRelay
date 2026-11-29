package com.example.javarelay.orderstatus.route.service;

import com.example.javarelay.datamanage.route.entity.Route;
import com.example.javarelay.datamanage.route.mapper.RouteMapper;
import com.example.javarelay.datamanage.route.provider.RouteProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Slf4j
@Service
public class RouteService {

    // 坐标量化精度：4 位小数约 11 米，同小区/同写字楼命中同一条路线
    private static final int SCALE = 4;

    @Autowired
    RouteMapper routeMapper;

    @Autowired
    RouteProvider routeProvider;

    // 先查库，没有就去高德拿并落库；拿不到返回 null
    public Route resolve(BigDecimal startLng, BigDecimal startLat, BigDecimal endLng, BigDecimal endLat) {

        if (startLng == null || startLat == null || endLng == null || endLat == null) {
            return null;
        }

        BigDecimal sLng = quantize(startLng);
        BigDecimal sLat = quantize(startLat);
        BigDecimal eLng = quantize(endLng);
        BigDecimal eLat = quantize(endLat);

        Route cached = routeMapper.selectByCoords(sLng, sLat, eLng, eLat);

        if (cached != null) {
            return cached;
        }

        Route fetched = routeProvider.fetch(sLng, sLat, eLng, eLat);

        if (fetched == null) {
            return null;
        }

        fetched.setStartLng(sLng);
        fetched.setStartLat(sLat);
        fetched.setEndLng(eLng);
        fetched.setEndLat(eLat);

        try {
            routeMapper.insert(fetched);
            log.info("路线入库 id={} {}km {}min", fetched.getId(), fetched.getDistanceKm(), fetched.getDurationMin());
            return fetched;
        } catch (DuplicateKeyException e) {
            // 并发下别人先插了，回查即可
            return routeMapper.selectByCoords(sLng, sLat, eLng, eLat);
        }
    }

    // 只查缓存，未命中就调高德但不落库。
    // 司机位置一直在变，每次都落库会把 route 表撑爆。
    public Route resolveTransient(BigDecimal startLng, BigDecimal startLat,
                                  BigDecimal endLng, BigDecimal endLat) {

        if (startLng == null || startLat == null || endLng == null || endLat == null) {
            return null;
        }

        BigDecimal sLng = quantize(startLng);
        BigDecimal sLat = quantize(startLat);
        BigDecimal eLng = quantize(endLng);
        BigDecimal eLat = quantize(endLat);

        Route cached = routeMapper.selectByCoords(sLng, sLat, eLng, eLat);

        if (cached != null) {
            return cached;
        }

        return routeProvider.fetch(sLng, sLat, eLng, eLat);
    }

    private BigDecimal quantize(BigDecimal value) {
        return value.setScale(SCALE, RoundingMode.HALF_UP);
    }
}