package com.example.javarelay.datamanage.service.impl;

import com.alibaba.fastjson2.JSON;
import com.example.javarelay.datamanage.constants.MessageConstants;
import com.example.javarelay.datamanage.constants.RatingTags;
import com.example.javarelay.datamanage.dto.MessageView;
import com.example.javarelay.datamanage.entity.OrderMessage;
import com.example.javarelay.datamanage.mapper.OrderMessageMapper;
import com.example.javarelay.datamanage.mapper.OrderQueryMapper;
import com.example.javarelay.datamanage.service.MessageService;
import com.example.javarelay.dto.Result;
import com.example.javarelay.orderstatus.entity.Order;
import com.example.javarelay.rootconstants.RootConstants;
import com.example.javarelay.userinform.infra.websocket.WsPublisher;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


@Slf4j
@Service
public class MessageServiceImpl implements MessageService {

    private static final String TYPE_CHAT = "chat";

    @Autowired
    OrderMessageMapper messageMapper;

    @Autowired
    OrderQueryMapper orderQueryMapper;

    @Autowired
    WsPublisher wsPublisher;

    @Override
    public Result sendByPassenger(Long passengerId, Long orderId, String content) {
        return send(passengerId, orderId, content, RatingTags.RATER_PASSENGER);
    }

    @Override
    public Result sendByDriver(Long driverId, Long orderId, String content) {
        return send(driverId, orderId, content, RatingTags.RATER_DRIVER);
    }

    private Result send(Long senderId, Long orderId, String content, String fromType) {

        if (senderId == null || orderId == null) {
            return Result.fail("参数不全");
        }

        String text = content == null ? "" : content.trim();

        if (text.isEmpty()) {
            return Result.fail("消息不能为空");
        }
        if (text.length() > MessageConstants.CONTENT_MAX) {
            return Result.fail("消息太长，最多 " + MessageConstants.CONTENT_MAX + " 字");
        }

        Order order = orderQueryMapper.selectOrder(orderId);

        if (order == null) {
            return Result.fail("订单不存在");
        }

        // 身份校验 + 确定接收方
        Long toId;
        String toType;

        if (RatingTags.RATER_PASSENGER.equals(fromType)) {
            if (!senderId.equals(order.getPassengerId())) {
                return Result.fail("不是你的订单");
            }
            toId = order.getDriverId();
            toType = RatingTags.RATER_DRIVER;
        } else {
            if (!senderId.equals(order.getDriverId())) {
                return Result.fail("不是你的订单");
            }
            toId = order.getPassengerId();
            toType = RatingTags.RATER_PASSENGER;
        }

        if (toId == null) {
            return Result.fail("订单还没有司机");
        }

        // 发送窗口：接了单之后、完成之前
        if (order.getStatus() == null || !MessageConstants.canSend(order.getStatus())) {
            return Result.fail("当前订单状态不能发消息");
        }

        OrderMessage message = new OrderMessage();
        message.setOrderId(orderId);
        message.setFromType(fromType);
        message.setFromId(senderId);
        message.setToType(toType);
        message.setToId(toId);
        message.setContent(text);

        messageMapper.insert(message);

        // 先落库再推送：推送失败不影响消息本身，对方轮询还能拉到
        pushToPeer(message);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("messageId", message.getId());
        body.put("createTime", LocalDateTime.now());

        return Result.success("已发送", body);
    }

    private void pushToPeer(OrderMessage message) {

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("type", TYPE_CHAT);
        payload.put("orderId", message.getOrderId());
        payload.put("messageId", message.getId());
        payload.put("fromType", message.getFromType());
        payload.put("content", message.getContent());

        int peerType = RatingTags.RATER_DRIVER.equals(message.getToType())
                ? RootConstants.DRIVER : RootConstants.PASSENGER;

        try {
            wsPublisher.push(peerType, message.getToId(), JSON.toJSONString(payload));
        } catch (Exception e) {
            // 对方不在线是正常情况，不能因为推送失败让发送失败
            log.error("消息推送失败 orderId={} toId={}", message.getOrderId(), message.getToId(), e);
        }
    }

    @Override
    public List<MessageView> list(Long orderId, long afterId, int limit) {

        int size = limit <= 0 ? MessageConstants.PAGE_DEFAULT
                : Math.min(limit, MessageConstants.PAGE_MAX);

        List<OrderMessage> rows = messageMapper.selectAfter(orderId, Math.max(0, afterId), size);
        List<MessageView> list = new ArrayList<>(rows.size());

        for (OrderMessage row : rows) {
            MessageView view = new MessageView();
            view.setId(row.getId());
            view.setOrderId(row.getOrderId());
            view.setFromType(row.getFromType());
            view.setContent(row.getContent());
            view.setCreateTime(row.getCreateTime());
            list.add(view);
        }
        return list;
    }
}
