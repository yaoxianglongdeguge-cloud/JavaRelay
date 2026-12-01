package com.example.javarelay.unit;

import com.example.javarelay.datamanage.constants.MessageConstants;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// 消息发送窗口：已接单之后、完成之前
class MessageWindowTest {

    @Test
    @DisplayName("派单中不让发：司机还没确认接单，发了就是骚扰可能拒单的人")
    void cannotSendWhileDispatching() {
        assertFalse(MessageConstants.canSend(0));
        assertFalse(MessageConstants.canSend(1));
    }

    @Test
    @DisplayName("已接单 / 已到达 可以发")
    void canSendAfterReceived() {
        assertTrue(MessageConstants.canSend(2));
        assertTrue(MessageConstants.canSend(4));
    }

    @Test
    @DisplayName("已完成之后不让发，但历史消息仍可读（读不受此约束）")
    void cannotSendAfterFinished() {
        assertFalse(MessageConstants.canSend(7));
    }

    @Test
    @DisplayName("已取消不让发")
    void cannotSendAfterCanceled() {
        assertFalse(MessageConstants.canSend(6));
    }

    @Test
    @DisplayName("长度上限与分页上限有明确值")
    void limits() {
        assertTrue(MessageConstants.CONTENT_MAX > 0);
        assertTrue(MessageConstants.PAGE_DEFAULT <= MessageConstants.PAGE_MAX);
    }
}
