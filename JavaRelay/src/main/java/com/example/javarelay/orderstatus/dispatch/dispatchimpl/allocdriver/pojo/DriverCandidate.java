package com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.pojo;

import lombok.Data;

@Data
public class DriverCandidate {

    private Long driverId;

    // 司机当前坐标
    private double lng;

    private double lat;

    // 与订单起点的距离（米），由引擎按订单逐个填充
    private double distance;

    // 空闲时长（毫秒）
    private long idleMillis;

    // 评分（driver_detail.score）
    private double score;

    // 司机选的乘客指标类型（drivers.type），决定司机侧权值怎么算
    private String type;

    // 目的地：有值说明司机在往这儿走，顺路规则只在这种时候生效
    private boolean hasDest;

    private double destLng;

    private double destLat;
}
