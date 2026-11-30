package com.example.javarelay.data.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("drivers")
public class Driver {

    @TableId(type = IdType.AUTO)
    private Long id;

    // 0空闲, 1接单中
    private Integer status;

    // 司机选的乘客指标类型，决定司机侧权值怎么算
    private String type;

    // 目的地：司机想去的方向，用于顺路派单。为空表示没设，顺路规则跳过
    private java.math.BigDecimal destLng;
    private java.math.BigDecimal destLat;
    private java.time.LocalDateTime destTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    // 每次更新自动刷新，空闲司机用它算空闲时长
    private LocalDateTime updateTime;
}