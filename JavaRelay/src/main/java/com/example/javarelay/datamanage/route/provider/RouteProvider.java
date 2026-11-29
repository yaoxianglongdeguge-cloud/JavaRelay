package com.example.javarelay.datamanage.route.provider;

import com.example.javarelay.datamanage.route.entity.Route;

import java.math.BigDecimal;

public interface RouteProvider {

    // 拿不到就返回 null，上层据此判定"没有这条路线"
    Route fetch(BigDecimal startLng, BigDecimal startLat, BigDecimal endLng, BigDecimal endLat);
}