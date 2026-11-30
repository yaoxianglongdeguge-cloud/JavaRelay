package com.example.javarelay.datamanage.dto;

import lombok.Data;

import java.math.BigDecimal;

// 司机位置/目的地上报体。司机 id 从 token 里取，不接受客户端传入，防止伪造
@Data
public class DriverLocationRequest {

    private BigDecimal lng;

    private BigDecimal lat;
}
