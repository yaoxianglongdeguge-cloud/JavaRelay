package com.example.javarelay.orderstatus.dispatch.dispatchimpl.driver.metric.impl;

import com.example.javarelay.datamanage.metrics.DriverMetricParams;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.driver.metric.DriverMetric;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.driver.pojo.DriverCandidate;
import lombok.Data;
import org.springframework.stereotype.Component;

@Data
@Component
public class IdleMetric implements DriverMetric {

    // 指标字段统一装在这个对象里
    private DriverMetricParams params = new DriverMetricParams();

    public IdleMetric() {
        // 装配自己的系数，覆盖默认值
        params.setIdleCapMillis(600_000L);
        params.setIdleWeight(1.0);
    }

    @Override
    public String type() {
        return "idle";
    }

    @Override
    public double score(DriverCandidate candidate) {

        long cap = params.getIdleCapMillis();
        long idle = Math.min(candidate.getIdleMillis(), cap);

        return params.getIdleWeight() * ((double) idle / cap);
    }
}