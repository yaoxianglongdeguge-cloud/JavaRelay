package com.example.javarelay.datamanage.constants;

import com.example.javarelay.orderstatus.constants.statusenum.OrderStatusEnum;

import java.util.Set;

// 消息规则：长度上限 + 允许发送的订单状态
public final class MessageConstants {

    private MessageConstants() {
    }

    public static final int CONTENT_MAX = 500;

    // 单次增量拉取的默认/最大条数
    public static final int PAGE_DEFAULT = 50;
    public static final int PAGE_MAX = 200;

    // 用白名单而不是区间：顺序状态值里 CANCELED(6) 夹在中间，
    // 写成区间会把"已取消"也放进来
    private static final Set<Integer> SENDABLE_STATUS = Set.of(
            OrderStatusEnum.RECEIVED.getCode(),
            OrderStatusEnum.ARRIVED.getCode());

    /**
     * 派单中(0/1)不让发：司机还没确认接单，等于给可能拒单的人发骚扰信息。
     * 已完成(7)/已取消(6)不让发：行程结束就断联，但历史消息仍可读。
     */
    public static boolean canSend(Integer status) {
        return status != null && SENDABLE_STATUS.contains(status);
    }
}
