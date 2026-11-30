package com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.metric.judgedriver.impl;

import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.metric.judgedriver.DriverMetric;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.pojo.DriverCandidate;
import org.springframework.stereotype.Component;

// 距离最近优先
@Component
public class DistanceMetric implements DriverMetric {

    // 超过这个距离直接判为不可用
    private static final double MAX_METERS = 5000;
    private static final double WEIGHT = 1.0;

    @Override
    public String type() {
        return "default";
    }

    @Override
    public double score(DriverCandidate candidate) {

        if (candidate.getDistance() > MAX_METERS) {
            return 0;
        }
        return WEIGHT * (1 - candidate.getDistance() / MAX_METERS);
    }
}
