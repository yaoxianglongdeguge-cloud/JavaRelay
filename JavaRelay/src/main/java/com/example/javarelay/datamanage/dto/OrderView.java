package com.example.javarelay.datamanage.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class OrderView {

    private Long orderId;

    private Integer status;

    // 已取消的订单 status 保留取消前的值，这里按 frozenAt 显示
    private String statusDesc;

    private Long driverId;

    private BigDecimal startLng;

    private BigDecimal startLat;

    private String startAddress;

    private BigDecimal endLng;

    private BigDecimal endLat;

    private String endAddress;

    private Long routeId;

    private BigDecimal distanceKm;

    private Integer durationMin;

    private BigDecimal estimatedPrice;

    private BigDecimal actualPrice;

    private String polyline;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    private LocalDateTime frozenAt;
}