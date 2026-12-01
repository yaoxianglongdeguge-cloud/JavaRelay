package com.example.javarelay.datamanage.service;

import com.example.javarelay.datamanage.dto.MessageView;
import com.example.javarelay.dto.Result;

import java.util.List;

public interface MessageService {

    // 乘客在订单里发言
    Result sendByPassenger(Long passengerId, Long orderId, String content);

    // 司机在订单里发言
    Result sendByDriver(Long driverId, Long orderId, String content);

    // 增量拉取，afterId=0 表示从头拉
    List<MessageView> list(Long orderId, long afterId, int limit);
}
