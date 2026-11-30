package com.example.javarelay.datamanage.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class ReverseView {

    // 归一化后的城市名（去掉「市」后缀），可直接用来查服务区
    private String city;

    private String district;

    private String address;

    private BigDecimal lng;

    private BigDecimal lat;
}