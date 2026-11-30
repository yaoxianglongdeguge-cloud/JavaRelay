package com.example.javarelay.orderstatus.dispatch.dispatchimpl.driver.metric.impl;

import com.example.javarelay.datamanage.metrics.DriverMetricParams;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.driver.metric.DriverMetric;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.driver.pojo.DriverCandidate;
import lombok.Data;
import org.springframework.stereotype.Component;

@Data
@Component
public class DistanceMetric implements DriverMetric {

    // 指标字段统一装在这个对象里
    private DriverMetricParams params = new DriverMetricParams();

    public DistanceMetric() {
        // 装配自己的系数，覆盖默认值
        params.setDistanceMaxMeters(5000);
        params.setDistanceWeight(1.0);
    }

    @Override
    public String type() {
        return "default";
    }

    @Override
    public double score(DriverCandidate candidate) {

        double max = params.getDistanceMaxMeters();

        if (candidate.getDistance() > max) {
            return 0;
        }
        return params.getDistanceWeight() * (1 - candidate.getDistance() / max);
    }
}