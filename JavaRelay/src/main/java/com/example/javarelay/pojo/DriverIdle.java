package com.example.javarelay.pojo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DriverIdle {

    private Long driverId;

    private LocalDateTime updateTime;

    private Double score;

    // 司机选的乘客指标类型
    private String type;
}