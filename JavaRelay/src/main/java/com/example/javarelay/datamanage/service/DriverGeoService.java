package com.example.javarelay.datamanage.service;

import com.example.javarelay.datamanage.dto.NearbyDriver;
import com.example.javarelay.dto.Result;
import org.springframework.data.geo.Point;

import java.math.BigDecimal;
import java.util.List;


public interface DriverGeoService {

    Result report(Long driverId, BigDecimal lng, BigDecimal lat);

    // 引擎内部调用，直接返回列表：失败让调用方决定怎么记日志，不用 Result 包一层
    List<NearbyDriver> nearby(BigDecimal lng, BigDecimal lat, double radiusMeters, int limit);

    Result isFresh(Long driverId);

    Result remove(Long driverId);

    // 取司机当前上报的坐标，没上报返回 null
    Point getPosition(Long driverId);

    // 目的地：司机想去哪，用于顺路派单
    Result setDestination(Long driverId, BigDecimal lng, BigDecimal lat);

    Result clearDestination(Long driverId);
}