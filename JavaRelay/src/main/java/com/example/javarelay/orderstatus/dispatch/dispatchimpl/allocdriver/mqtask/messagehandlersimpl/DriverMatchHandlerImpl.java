package com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.mqtask.messagehandlersimpl;

import com.alibaba.fastjson2.JSON;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.mqtask.messagecells.DriverMatchMessage;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.pojo.DriverMatchJob;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.queue.DriverMatchQueue;
import com.example.javarelay.orderstatus.entity.OrderDetail;
import com.example.javarelay.orderstatus.mapper.OrderDetailMapper;
import com.example.javarelay.orderstatus.pojo.OrderRouteInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RocketMQMessageListener(topic = "jr_match_driver", consumerGroup = "jr_match_driver_group")
public class DriverMatchHandlerImpl implements RocketMQListener<String> {

    @Autowired
    OrderDetailMapper orderDetailMapper;

    @Autowired
    DriverMatchQueue driverMatchQueue;

    @Override
    public void onMessage(String body) {

        DriverMatchMessage cell = JSON.parseObject(body, DriverMatchMessage.class);

        if (cell == null || cell.getMsg() == null) {
            log.warn("派司机消息格式错误: {}", body);
            return;
        }

        Long orderId = cell.getMsg().getOrderId();
        Long passengerId = cell.getMsg().getPassengerId();

        OrderDetail detail = orderDetailMapper.selectByOrderId(orderId);

        OrderRouteInfo route = detail == null ? null : detail.deserializeRouteInfo();

        if (route == null || route.getStartLng() == null || route.getStartLat() == null) {
            log.warn("订单 {} 缺少起点，无法派司机", orderId);
            return;
        }

        // 只塞类型，具体指标由引擎解析，和司机侧的 DriverCandidate.type 对称
        String type = detail.getDriverType() == null ? "default" : detail.getDriverType();

        DriverMatchJob job = new DriverMatchJob();
        job.setOrderId(orderId);
        job.setPassengerId(passengerId);
        job.setType(type);
        job.setStartLng(route.getStartLng().doubleValue());
        job.setStartLat(route.getStartLat().doubleValue());
        job.setEnqueueAt(System.currentTimeMillis());

        if (!driverMatchQueue.offer(job)) {
            // 入队失败不能吞掉，抛出去交给 MQ 重试
            throw new RuntimeException("派司机任务入队失败 orderId=" + orderId);
        }

        log.info("派司机任务入队 orderId={} type={} 队列={}", orderId, type, driverMatchQueue.size());
    }
}
