package com.example.javarelay.datamanage.entity;

import lombok.Data;

import java.time.LocalDateTime;

// 订单内即时消息：一次行程就是一个会话，不需要单独的会话表
@Data
public class OrderMessage {

    private Long id;

    private Long orderId;

    // PASSENGER / DRIVER
    private String fromType;

    private Long fromId;

    // 接收方在发送时确定并落库：读消息不用再查订单，也不会被后来的状态变化影响
    private String toType;

    private Long toId;

    private String content;

    private LocalDateTime createTime;
}
