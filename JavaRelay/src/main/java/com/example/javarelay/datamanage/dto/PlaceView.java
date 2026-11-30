package com.example.javarelay.datamanage.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class PlaceView {

    private String name;

    private String address;

    private String district;

    private BigDecimal lng;

    private BigDecimal lat;
}