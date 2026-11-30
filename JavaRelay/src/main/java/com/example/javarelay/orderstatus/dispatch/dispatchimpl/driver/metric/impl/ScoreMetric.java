package com.example.javarelay.orderstatus.dispatch.dispatchimpl.driver.metric.impl;

import com.example.javarelay.datamanage.metrics.DriverMetricParams;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.driver.metric.DriverMetric;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.driver.pojo.DriverCandidate;
import lombok.Data;
import org.springframework.stereotype.Component;

@Data
@Component
public class ScoreMetric implements DriverMetric {

    // 指标字段统一装在这个对象里
    private DriverMetricParams params = new DriverMetricParams();

    public ScoreMetric() {
        // 装配自己的系数，覆盖默认值
        params.setScoreMin(3.0);
        params.setScoreMax(5.0);
        params.setScoreWeight(1.0);
    }

    @Override
    public String type() {
        return "score";
    }

    @Override
    public double score(DriverCandidate candidate) {

        double min = params.getScoreMin();
        double max = params.getScoreMax();

        if (candidate.getScore() < min) {
            return 0;
        }
        if (candidate.getScore() >= max) {
            return params.getScoreWeight();
        }
        return params.getScoreWeight() * (candidate.getScore() - min) / (max - min);
    }
}