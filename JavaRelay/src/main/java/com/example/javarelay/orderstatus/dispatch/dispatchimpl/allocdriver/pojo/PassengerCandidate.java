package com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.pojo;

import lombok.Data;

// 订单侧（乘客侧）候选：司机评价这单乘客时能看到的指标
// 起点不在这里维护（在 DriverMatchJob 上），但终点要留着：
// 顺路判定要算"接客→送达→去自己目的地"的完整路径，缺了终点就算不准
@Data
public class PassengerCandidate {

    private Long orderId;

    private Long passengerId;

    // 批量查询带出的路线快照，转成 tripKm / 终点坐标后清掉
    private String routeSnapshot;

    // 乘客终点，顺路判定用
    private double endLng;

    private double endLat;

    // 行程长度（公里）。派单阶段路线还没算，用的是起终点直线距离
    private double tripKm;

    // 乘客评分
    private double score;
}
