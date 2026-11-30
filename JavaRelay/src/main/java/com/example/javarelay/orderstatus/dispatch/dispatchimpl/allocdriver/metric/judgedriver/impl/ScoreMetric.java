package com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.metric.judgedriver.impl;

import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.metric.judgedriver.DriverMetric;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.pojo.DriverCandidate;
import org.springframework.stereotype.Component;

// 评分最高优先：低于下限直接不可用
@Component
public class ScoreMetric implements DriverMetric {

    private static final double SCORE_MIN = 3.0;
    private static final double SCORE_MAX = 5.0;
    private static final double WEIGHT = 1.0;

    @Override
    public String type() {
        return "score";
    }

    @Override
    public double score(DriverCandidate candidate) {

        if (candidate.getScore() < SCORE_MIN) {
            return 0;
        }
        if (candidate.getScore() >= SCORE_MAX) {
            return WEIGHT;
        }
        return WEIGHT * (candidate.getScore() - SCORE_MIN) / (SCORE_MAX - SCORE_MIN);
    }
}
