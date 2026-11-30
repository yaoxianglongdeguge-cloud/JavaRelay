package com.example.javarelay.datamanage.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class DriverLocationView {

    private Long orderId;

    private Long driverId;

    private BigDecimal lng;

    private BigDecimal lat;
}