package com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.metric.judgepassenger.impl;

import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.metric.judgepassenger.PassengerMetric;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.pojo.PassengerCandidate;
import org.springframework.stereotype.Component;

// 长途优先：司机偏好跑长单
@Component
public class TripPassengerMetric implements PassengerMetric {

    // 超过 20 公里一律算满分
    private static final double TRIP_CAP_KM = 20.0;
    private static final double WEIGHT = 1.0;

    @Override
    public String type() {
        return "trip";
    }

    @Override
    public double score(PassengerCandidate candidate) {

        double km = Math.min(Math.max(candidate.getTripKm(), 0), TRIP_CAP_KM);

        return WEIGHT * (km / TRIP_CAP_KM);
    }
}
