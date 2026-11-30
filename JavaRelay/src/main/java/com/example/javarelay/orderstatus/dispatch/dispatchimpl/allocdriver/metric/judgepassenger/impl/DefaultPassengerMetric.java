package com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.metric.judgepassenger.impl;

import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.metric.judgepassenger.PassengerMetric;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.pojo.PassengerCandidate;
import org.springframework.stereotype.Component;

// 默认策略：司机没有偏好，对乘客一视同仁
// 返回恒 1，乘积后不改变乘客侧排序，等价于"只看乘客侧指标"
@Component
public class DefaultPassengerMetric implements PassengerMetric {

    @Override
    public String type() {
        return "default";
    }

    @Override
    public double score(PassengerCandidate candidate) {
        return 1.0;
    }
}
