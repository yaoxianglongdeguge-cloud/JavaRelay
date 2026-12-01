package com.example.javarelay.datamanage.dto;

import lombok.Data;

import java.time.LocalDateTime;

// 返回给前端的消息体（不含对方 id，前端只需要知道是谁说的）
@Data
public class MessageView {

    private Long id;

    private Long orderId;

    private String fromType;

    private String content;

    private LocalDateTime createTime;
}
