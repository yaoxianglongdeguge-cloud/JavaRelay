package com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.pojo;

import lombok.Data;

//队列一个任务
@Data
public class DriverMatchJob {

    private Long orderId;

    private Long passengerId;

    // 乘客侧指标（订单维度），由 PassengerFinder 统一查出来注入
    private PassengerCandidate passenger;

    // 乘客选的目标类型，和 DriverCandidate.type 对称；具体指标由引擎按 type 解析
    private String type;

    // 订单起点，用来算与候选司机的距离
    private double startLng;

    private double startLat;

    private long enqueueAt;
}
