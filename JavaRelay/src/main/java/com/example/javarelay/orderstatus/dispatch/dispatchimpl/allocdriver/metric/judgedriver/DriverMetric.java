package com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.metric.judgedriver;

import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.pojo.DriverCandidate;

//订单要求的指标系数调用接口
public interface DriverMetric {

    String type();

    // 越高越优先；<= 0 表示不可用
    double score(DriverCandidate candidate);
}