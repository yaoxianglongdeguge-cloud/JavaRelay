package com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.metric.judgepassenger;

import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.pojo.PassengerCandidate;

// 司机侧指标：司机愿意接什么样乘客
public interface PassengerMetric {

    String type();

    // 越高越优先；<= 0 表示这单对司机不可用
    double score(PassengerCandidate candidate);
}
