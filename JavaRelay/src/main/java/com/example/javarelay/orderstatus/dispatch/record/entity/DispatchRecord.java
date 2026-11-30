package com.example.javarelay.orderstatus.dispatch.record.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("dispatch_record")
public class DispatchRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;

    // ASSIGNED / REJECTED / NO_CANDIDATE / TIMEOUT
    private String event;

    // NO_CANDIDATE / TIMEOUT 时为空
    private Long driverId;

    private String metricType;

    private Integer distanceM;

    private BigDecimal weight;

    // 该事件距订单上次状态变更的毫秒数
    private Integer waitMs;

    private LocalDateTime createTime;
}