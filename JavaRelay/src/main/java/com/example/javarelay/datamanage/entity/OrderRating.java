package com.example.javarelay.datamanage.entity;

import lombok.Data;

import java.time.LocalDateTime;

// 原始评价：一行一次评价，维度分拆列
// PASSENGER 方向用 p_* 四列，DRIVER 方向用 d_* 四列，另一方向的列为 NULL
@Data
public class OrderRating {

    private Long id;

    private Long orderId;

    // PASSENGER = 乘客评司机，DRIVER = 司机评乘客
    private String raterType;

    private Long raterId;

    // 被评价人：PASSENGER 方向是司机 id，DRIVER 方向是乘客 id
    private Long targetId;

    private Integer pClean;
    private Integer pSmooth;
    private Integer pPolite;
    private Integer pRoute;

    private Integer dPunctual;
    private Integer dComm;
    private Integer dPickup;
    private Integer dStable;

    private String comment;

    private LocalDateTime createTime;
}
