package com.example.javarelay.datamanage.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class PickupRouteView {

    private Long orderId;

    private Long driverId;

    // 司机当前位置
    private BigDecimal driverLng;

    private BigDecimal driverLat;

    // 乘客上车点（订单起点）
    private BigDecimal startLng;

    private BigDecimal startLat;

    private BigDecimal distanceKm;

    private Integer durationMin;

    private String polyline;
}