package com.example.javarelay.datamanage.route.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class Route {

    private Long id;

    private BigDecimal startLng;

    private BigDecimal startLat;

    private BigDecimal endLng;

    private BigDecimal endLat;

    private BigDecimal distanceKm;

    private Integer durationMin;

    private String polyline;

    private String source;

    private LocalDateTime createTime;
}