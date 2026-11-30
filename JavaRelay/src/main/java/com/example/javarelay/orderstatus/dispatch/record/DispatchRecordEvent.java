package com.example.javarelay.orderstatus.dispatch.record;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class DispatchRecordEvent {

    //派出去
    public static final String ASSIGNED = "ASSIGNED";
    //被拒单
    public static final String REJECTED = "REJECTED";
    //没有可选的候选司机
    public static final String NO_CANDIDATE = "NO_CANDIDATE";
    //超时
    public static final String TIMEOUT = "TIMEOUT";

    private String event;

    private Long orderId;

    private Long driverId;

    private String metricType;

    private Integer distanceM;

    private BigDecimal weight;

    private Integer waitMs;

    public static DispatchRecordEvent assigned(Long orderId, Long driverId, String metricType,
                                               Integer distanceM, BigDecimal weight, Integer waitMs) {
        DispatchRecordEvent e = base(ASSIGNED, orderId, waitMs);
        e.setDriverId(driverId);
        e.setMetricType(metricType);
        e.setDistanceM(distanceM);
        e.setWeight(weight);
        return e;
    }

    public static DispatchRecordEvent rejected(Long orderId, Long driverId, Integer waitMs) {
        DispatchRecordEvent e = base(REJECTED, orderId, waitMs);
        e.setDriverId(driverId);
        return e;
    }

    public static DispatchRecordEvent noCandidate(Long orderId, String metricType, Integer waitMs) {
        DispatchRecordEvent e = base(NO_CANDIDATE, orderId, waitMs);
        e.setMetricType(metricType);
        return e;
    }

    public static DispatchRecordEvent timeout(Long orderId, String metricType, Integer waitMs) {
        DispatchRecordEvent e = base(TIMEOUT, orderId, waitMs);
        e.setMetricType(metricType);
        return e;
    }

    private static DispatchRecordEvent base(String event, Long orderId, Integer waitMs) {
        DispatchRecordEvent e = new DispatchRecordEvent();
        e.setEvent(event);
        e.setOrderId(orderId);
        e.setWaitMs(waitMs);
        return e;
    }
}