package com.example.javarelay.orderstatus.price.service;

import com.example.javarelay.orderstatus.price.service.PriceService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PriceServiceTest {

    private final PriceService service = new PriceService();

    @Test
    @DisplayName("公里在起步价内，只加时长费")
    void withinBase() {
        assertEquals(new BigDecimal("12.50"), service.compute(new BigDecimal("2.00"), 5));
    }

    @Test
    @DisplayName("刚好起步价公里")
    void exactlyBaseKm() {
        assertEquals(new BigDecimal("10.00"), service.compute(new BigDecimal("3.00"), 0));
    }

    @Test
    @DisplayName("里程 + 时长")
    void kmAndMinutes() {
        assertEquals(new BigDecimal("16.23"), service.compute(new BigDecimal("3.09"), 12));
    }

    @Test
    @DisplayName("远距离")
    void far() {
        assertEquals(new BigDecimal("42.50"), service.compute(new BigDecimal("10.00"), 30));
    }

    @Test
    @DisplayName("空值按 0 处理")
    void nullSafe() {
        assertEquals(new BigDecimal("10.00"), service.compute(null, null));
    }
}