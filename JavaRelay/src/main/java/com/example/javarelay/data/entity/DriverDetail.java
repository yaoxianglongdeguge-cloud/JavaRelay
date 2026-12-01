package com.example.javarelay.data.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.ToString;

import java.time.LocalDateTime;

@Data
@TableName("driver_detail")
public class DriverDetail {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long driverId;


    private String nickname;

    @ToString.Exclude
    private String password;
    @ToString.Exclude
    private String phone;

    private Double score;

    // 评价汇总：由 RatingAggregateTask 每 24 小时算一次
    private Integer ratingCount;
    private Integer ratingBad;
    private java.math.BigDecimal avgClean;
    private java.math.BigDecimal avgSmooth;
    private java.math.BigDecimal avgPolite;
    private java.math.BigDecimal avgRoute;
    private LocalDateTime ratingTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
