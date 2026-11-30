package com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.metric.judgepassenger.impl;

import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.metric.judgepassenger.PassengerMetric;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.pojo.PassengerCandidate;
import org.springframework.stereotype.Component;

// 好乘客优先：按乘客评分排
@Component
public class ScorePassengerMetric implements PassengerMetric {

    private static final double SCORE_MIN = 3.0;
    private static final double SCORE_MAX = 5.0;
    private static final double WEIGHT = 1.0;

    @Override
    public String type() {
        return "score";
    }

    @Override
    public double score(PassengerCandidate candidate) {

        if (candidate.getScore() < SCORE_MIN) {
            return 0;
        }
        if (candidate.getScore() >= SCORE_MAX) {
            return WEIGHT;
        }
        return WEIGHT * (candidate.getScore() - SCORE_MIN) / (SCORE_MAX - SCORE_MIN);
    }
}
