package com.example.javarelay.data.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.ToString;

import java.time.LocalDateTime;

@Data
@TableName("passengers")
public class Passenger {
    @TableId(type = IdType.AUTO)
    private Long passengerId;
    @ToString.Exclude
    private String password;
    @ToString.Exclude
    private String phone;
    private String nickname;
    // 乘客评分，司机侧指标会用到
    private Double score;

    // 评价汇总：由 RatingAggregateTask 每 24 小时算一次
    private Integer ratingCount;
    private Integer ratingBad;
    private java.math.BigDecimal avgPunctual;
    private java.math.BigDecimal avgComm;
    private java.math.BigDecimal avgPickup;
    private java.math.BigDecimal avgStable;
    private java.time.LocalDateTime ratingTime;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
