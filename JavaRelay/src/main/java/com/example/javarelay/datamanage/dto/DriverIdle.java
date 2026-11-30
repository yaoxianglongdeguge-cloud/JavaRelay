package com.example.javarelay.datamanage.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DriverIdle {

    private Long driverId;

    private LocalDateTime updateTime;

    private Double score;

    // 司机选的乘客指标类型
    private String type;

    // 目的地（顺路派单用），没设就是 null
    private java.math.BigDecimal destLng;
    private java.math.BigDecimal destLat;
    private java.time.LocalDateTime destTime;
}