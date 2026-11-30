package com.example.javarelay.orderstatus.dispatch.dto;

import com.example.javarelay.orderstatus.pojo.OrderRouteInfo;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class DispatchData {

    private Long driverId;

    private OrderRouteInfo route;

    private BigDecimal estimatedPrice;

    // 非空表示这个环节失败
    private String failReason;

    // 失败是否值得重试：司机被占用这类暂时性失败为 true，订单状态已变为 false
    private boolean retryable;
}