package com.example.javarelay.datamanage.service;

import com.example.javarelay.dto.Result;
import org.springframework.data.geo.Point;

import java.math.BigDecimal;


public interface DriverGeoService {

    Result report(Long driverId, BigDecimal lng, BigDecimal lat);

    Result nearby(BigDecimal lng, BigDecimal lat, double radiusMeters, int limit);

    Result isFresh(Long driverId);

    Result remove(Long driverId);

    // 取司机当前上报的坐标，没上报返回 null
    Point getPosition(Long driverId);
}