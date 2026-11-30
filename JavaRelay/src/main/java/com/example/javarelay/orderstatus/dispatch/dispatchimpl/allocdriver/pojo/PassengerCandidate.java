package com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.pojo;

import lombok.Data;

// 订单侧（乘客侧）候选：司机评价这单乘客时能看到的指标
// 起终点不在这里维护：起点在 DriverMatchJob 上，终点只在算 tripKm 时用一次
@Data
public class PassengerCandidate {

    private Long orderId;

    private Long passengerId;

    // 批量查询带出的路线快照，转成 tripKm 后清掉，指标本身用不到
    private String routeSnapshot;

    // 行程长度（公里）。派单阶段路线还没算，用的是起终点直线距离
    private double tripKm;

    // 乘客评分
    private double score;
}
