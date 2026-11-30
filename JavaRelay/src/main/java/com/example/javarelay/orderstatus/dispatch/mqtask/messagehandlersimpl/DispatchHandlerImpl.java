package com.example.javarelay.orderstatus.dispatch.mqtask.messagehandlersimpl;

import com.alibaba.fastjson2.JSON;
import com.example.javarelay.dto.Result;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.DriverMatchConstants;
import com.example.javarelay.orderstatus.dispatch.dto.DispatchData;
import com.example.javarelay.orderstatus.dispatch.mqtask.messagecells.DispatchMessage;
import com.example.javarelay.orderstatus.dispatch.service.DispatchService;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RocketMQMessageListener(topic = "jr_dispatch", consumerGroup = "jr_dispatch_group")
public class DispatchHandlerImpl implements RocketMQListener<String> {

    @Autowired
    DispatchService dispatchService;

    @Autowired
    ApplicationEventPublisher eventPublisher;

    @Override
    public void onMessage(String body) {

        DispatchMessage cell = JSON.parseObject(body, DispatchMessage.class);

        if (cell == null || cell.getMsg() == null) {
            log.warn("派单消息格式错误: {}", body);
            return;
        }

        DispatchMessage.msg msg = cell.getMsg();

        if (msg.isDone()) {
            handleAfter(msg);
        } else {
            handleBefore(msg);
        }
    }

    // 处理前：只算不写库
    private void handleBefore(DispatchMessage.msg msg) {

        Long orderId = msg.getOrderId();
        Long passengerId = msg.getPassengerId();

        DispatchData data;

        try {
            data = dispatchService.prepare(msg.getStep(), orderId, passengerId);
        } catch (Exception e) {
            log.error("环节准备失败 orderId={} step={}", orderId, msg.getStep(), e);
            return;
        }

        if (data == null) {
            log.info("环节未完成，等待后续 orderId={} step={}", orderId, msg.getStep());
            return;
        }

        eventPublisher.publishEvent(
                new DispatchMessage(orderId, passengerId, msg.getStep(), true, data, msg.getRetry()));
    }

    // 处理后：只写库
    private void handleAfter(DispatchMessage.msg msg) {

        Long orderId = msg.getOrderId();
        Long passengerId = msg.getPassengerId();

        Result result;

        try {
            result = dispatchService.commit(msg.getStep(), orderId, passengerId, msg.getData());
        } catch (Exception e) {
            log.error("环节落库失败 orderId={} step={}", orderId, msg.getStep(), e);
            return;
        }

        if (result == null || result.getCode() != 200) {
            retry(msg, result == null ? "null" : result.getMessage());
            return;
        }

        log.info("环节完成 orderId={} step={} result={}", orderId, msg.getStep(), result.getMessage());

        DispatchMessage.Step next = msg.getStep().next();

        if (next == null) {
            return;
        }

        eventPublisher.publishEvent(new DispatchMessage(orderId, passengerId, next));
    }

    // 落库失败后的处理：暂时性失败重新入队，其余直接放弃
    private void retry(DispatchMessage.msg msg, String reason) {

        Long orderId = msg.getOrderId();
        DispatchData data = msg.getData();

        // 只有派单环节、且属于暂时性失败才重试
        if (msg.getStep() != DispatchMessage.Step.DRIVER || data == null || !data.isRetryable()) {
            log.warn("环节落库未通过 orderId={} step={} reason={}", orderId, msg.getStep(), reason);
            return;
        }

        Long driverId = data.getDriverId();

        if (msg.getRetry() >= DriverMatchConstants.MAX_RETRY) {
            log.warn("派单重试次数用尽，按无可用司机处理 orderId={} driverId={} retry={} reason={}",
                    orderId, driverId, msg.getRetry(), reason);
            // 走"没匹配到司机"的收尾：取消订单并告知乘客
            DispatchData giveUp = new DispatchData();
            giveUp.setFailReason("附近暂无可用司机");
            eventPublisher.publishEvent(new DispatchMessage(orderId, msg.getPassengerId(),
                    DispatchMessage.Step.DRIVER, true, giveUp, msg.getRetry()));
            return;
        }

        log.info("派单失败，重新入队 orderId={} driverId={} retry={} reason={}",
                orderId, driverId, msg.getRetry() + 1, reason);

        // 回到处理前阶段，重新找候选司机；下一轮引擎批次（约 500ms）会再试
        eventPublisher.publishEvent(new DispatchMessage(orderId, msg.getPassengerId(),
                DispatchMessage.Step.DRIVER, false, null, msg.getRetry() + 1));
    }}
