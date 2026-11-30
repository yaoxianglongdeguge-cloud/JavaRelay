package com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.metric.judgedriver.impl;

import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.metric.judgedriver.DriverMetric;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.pojo.DriverCandidate;
import org.springframework.stereotype.Component;

// 空闲最久优先
@Component
public class IdleMetric implements DriverMetric {

    // 空闲超过 10 分钟一律算满分，避免老司机无限占优
    private static final long IDLE_CAP_MILLIS = 600_000L;
    private static final double WEIGHT = 1.0;

    @Override
    public String type() {
        return "idle";
    }

    @Override
    public double score(DriverCandidate candidate) {

        long idle = Math.min(candidate.getIdleMillis(), IDLE_CAP_MILLIS);

        return WEIGHT * ((double) idle / IDLE_CAP_MILLIS);
    }
}
