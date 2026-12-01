package com.example.javarelay.datamanage.dto;

import lombok.Data;

// 聚合查询的一行：某个被评价人在窗口内的统计
@Data
public class RatingAggRow {

    private Long targetId;

    private int total;

    private int bad;

    // 四个维度的均值，顺序与 RatingTags 中该方向的维度顺序一致
    private Double avg1;
    private Double avg2;
    private Double avg3;
    private Double avg4;
}
