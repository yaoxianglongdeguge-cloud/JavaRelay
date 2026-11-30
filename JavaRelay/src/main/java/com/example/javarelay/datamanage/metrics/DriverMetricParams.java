package com.example.javarelay.datamanage.metrics;

import lombok.Data;

// 所有指标字段集中在这里，带默认值。
// 各指标只持有一个本对象，装配时用自己的系数覆盖需要的那几个。
@Data
public class DriverMetricParams {

    // ---------- 距离 ----------
    // 超过这个距离不参与派单（米）
    private double distanceMaxMeters = 5000;

    private double distanceWeight = 1.0;

    // ---------- 空闲 ----------
    // 空闲超过这个时长按满分算（毫秒）
    private long idleCapMillis = 600_000L;

    private double idleWeight = 1.0;

    // ---------- 评分 ----------
    // 低于这个分不派
    private double scoreMin = 3.0;

    // 达到这个分算满分
    private double scoreMax = 5.0;

    private double scoreWeight = 1.0;
}