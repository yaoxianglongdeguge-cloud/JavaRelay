package com.example.javarelay.orderstatus.price;

import java.math.BigDecimal;

public final class PriceConstants {

    private PriceConstants() {
    }

    // 起步价
    public static final BigDecimal BASE_PRICE = new BigDecimal("10.00");

    // 起步价含的公里数
    public static final BigDecimal FREE_KM = new BigDecimal("3.00");

    // 超出部分每公里
    public static final BigDecimal PER_KM = new BigDecimal("2.50");

    // 每分钟时长费
    public static final BigDecimal PER_MINUTE = new BigDecimal("0.50");
}