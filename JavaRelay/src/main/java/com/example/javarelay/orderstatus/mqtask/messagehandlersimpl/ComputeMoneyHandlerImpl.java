package com.example.javarelay.orderstatus.mqtask.messagehandlersimpl;

import com.alibaba.fastjson2.JSON;
import com.example.javarelay.orderstatus.mqtask.messagecells.ComputeMoneyMessage;
import com.example.javarelay.orderstatus.service.OrderService;
import com.example.javarelay.orderstatus.price.service.PriceService;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Slf4j
@Component
@RocketMQMessageListener(topic = "jr_computemoney", consumerGroup = "jr_computemoney_group")
public class ComputeMoneyHandlerImpl implements RocketMQListener<String> {

    @Autowired
    PriceService priceService;

    @Autowired
    OrderService orderService;

    @Override
    public void onMessage(String body) {

        ComputeMoneyMessage cell = JSON.parseObject(body, ComputeMoneyMessage.class);

        if (cell == null || cell.getMsg() == null) {
            log.warn("金额计算消息格式错误: {}", body);
            return;
        }

        Long orderId = cell.getMsg().getOrderId();

        BigDecimal money = priceService.settle(orderId);

        if (money == null) {
            log.warn("订单 {} 没有预估价，无法结算", orderId);
            return;
        }

        if (orderService.settleOrder(orderId, money)) {
            log.info("订单 {} 结算完成金额 {}", orderId, money);
        }
    }
}