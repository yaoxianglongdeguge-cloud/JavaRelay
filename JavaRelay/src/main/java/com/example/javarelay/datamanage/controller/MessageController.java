package com.example.javarelay.datamanage.controller;

import com.example.javarelay.datamanage.dto.SendMessageRequest;
import com.example.javarelay.datamanage.service.MessageService;
import com.example.javarelay.dto.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// 订单内即时消息：发送走 HTTP，接收走 WebSocket 推送
@RestController
public class MessageController {

    @Autowired
    MessageService messageService;

    @PostMapping("/passenger/order/{orderId}/message")
    public Result sendAsPassenger(@RequestAttribute("userId") Long passengerId,
                                  @PathVariable("orderId") Long orderId,
                                  @RequestBody SendMessageRequest request) {
        return messageService.sendByPassenger(passengerId, orderId,
                request == null ? null : request.getContent());
    }

    @PostMapping("/driver/order/{orderId}/message")
    public Result sendAsDriver(@RequestAttribute("userId") Long driverId,
                               @PathVariable("orderId") Long orderId,
                               @RequestBody SendMessageRequest request) {
        return messageService.sendByDriver(driverId, orderId,
                request == null ? null : request.getContent());
    }

    // 增量拉取：afterId 传上一次返回的最大 id，首屏传 0
    @GetMapping("/passenger/order/{orderId}/messages")
    public Result listAsPassenger(@PathVariable("orderId") Long orderId,
                                  @RequestParam(name = "afterId", defaultValue = "0") long afterId,
                                  @RequestParam(name = "limit", defaultValue = "50") int limit) {
        return Result.success("查询成功", messageService.list(orderId, afterId, limit));
    }

    @GetMapping("/driver/order/{orderId}/messages")
    public Result listAsDriver(@PathVariable("orderId") Long orderId,
                               @RequestParam(name = "afterId", defaultValue = "0") long afterId,
                               @RequestParam(name = "limit", defaultValue = "50") int limit) {
        return Result.success("查询成功", messageService.list(orderId, afterId, limit));
    }
}
