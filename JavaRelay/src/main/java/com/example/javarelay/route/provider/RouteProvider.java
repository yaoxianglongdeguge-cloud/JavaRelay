package com.example.javarelay.route.provider;

import com.example.javarelay.route.entity.Route;

import java.math.BigDecimal;

public interface RouteProvider {

    // 拿不到就返回 null，上层据此判定"没有这条路线"
    Route fetch(BigDecimal startLng, BigDecimal startLat, BigDecimal endLng, BigDecimal endLat);
}