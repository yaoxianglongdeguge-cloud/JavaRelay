package com.example.javarelay.datamanage.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class ServiceAreaView {

    private String city;

    private BigDecimal centerLng;

    private BigDecimal centerLat;

    // 服务半径（米）
    private Integer radius;
}