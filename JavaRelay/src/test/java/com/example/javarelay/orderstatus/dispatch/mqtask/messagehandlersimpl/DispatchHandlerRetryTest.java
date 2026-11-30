package com.example.javarelay.orderstatus.dispatch.mqtask.messagehandlersimpl;

import com.alibaba.fastjson2.JSON;
import com.example.javarelay.dto.Result;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.DriverMatchConstants;
import com.example.javarelay.orderstatus.dispatch.dto.DispatchData;
import com.example.javarelay.orderstatus.dispatch.mqtask.messagecells.DispatchMessage;
import com.example.javarelay.orderstatus.dispatch.service.DispatchService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DispatchHandlerRetryTest {

    private DispatchService dispatchService;
    private ApplicationEventPublisher publisher;
    private DispatchHandlerImpl handler;

    @BeforeEach
    void setUp() {
        dispatchService = mock(DispatchService.class);
        publisher = mock(ApplicationEventPublisher.class);
        handler = new DispatchHandlerImpl();
        handler.dispatchService = dispatchService;
        handler.eventPublisher = publisher;
    }

    private DispatchData data(boolean retryable, Long driverId) {
        DispatchData d = new DispatchData();
        d.setDriverId(driverId);
        d.setRetryable(retryable);
        return d;
    }

    private void deliver(DispatchMessage message) {
        handler.onMessage(JSON.toJSONString(message));
    }

    @Test
    @DisplayName("司机被占用：重新入队，重试次数 +1")
    void retryWhenDriverBusy() {

        DispatchData d = data(true, 7L);
        when(dispatchService.commit(DispatchMessage.Step.DRIVER, 1L, 2L, d))
                .thenReturn(Result.fail("司机已被占用"));

        deliver(new DispatchMessage(1L, 2L, DispatchMessage.Step.DRIVER, true, d, 0));

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(publisher).publishEvent(captor.capture());

        DispatchMessage published = (DispatchMessage) captor.getValue();
        assertEquals(DispatchMessage.Step.DRIVER, published.getMsg().getStep());
        assertFalse(published.getMsg().isDone(), "应当回到处理前阶段");
        assertEquals(1, published.getMsg().getRetry(), "重试次数要 +1");
        assertNull(published.getMsg().getData(), "重新候选时不该带旧的派单数据");
    }

    @Test
    @DisplayName("重试次数透传：commit 后不会归零")
    void retryCountSurvivesPrepare() {

        DispatchData prepared = data(false, null);
        when(dispatchService.prepare(DispatchMessage.Step.DRIVER, 1L, 2L)).thenReturn(prepared);

        deliver(new DispatchMessage(1L, 2L, DispatchMessage.Step.DRIVER, false, null, 3));

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(publisher).publishEvent(captor.capture());

        DispatchMessage published = (DispatchMessage) captor.getValue();
        assertTrue(published.getMsg().isDone());
        assertEquals(3, published.getMsg().getRetry(), "重试次数必须透传，否则会无限重试");
    }

    @Test
    @DisplayName("订单状态已变：不重试")
    void noRetryWhenOrderChanged() {

        DispatchData d = data(false, 7L);
        when(dispatchService.commit(DispatchMessage.Step.DRIVER, 1L, 2L, d))
                .thenReturn(Result.fail("派单状态变更失败: ORDER_CHANGE_FAIL"));

        deliver(new DispatchMessage(1L, 2L, DispatchMessage.Step.DRIVER, true, d, 0));

        verify(publisher, never()).publishEvent(any());
    }

    @Test
    @DisplayName("重试用尽：按无可用司机收尾")
    void giveUpAfterMaxRetry() {

        DispatchData d = data(true, 7L);
        when(dispatchService.commit(DispatchMessage.Step.DRIVER, 1L, 2L, d))
                .thenReturn(Result.fail("司机已被占用"));

        deliver(new DispatchMessage(1L, 2L, DispatchMessage.Step.DRIVER, true, d,
                DriverMatchConstants.MAX_RETRY));

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(publisher).publishEvent(captor.capture());

        DispatchMessage published = (DispatchMessage) captor.getValue();
        assertTrue(published.getMsg().isDone());
        assertNotNull(published.getMsg().getData());
        assertNotNull(published.getMsg().getData().getFailReason(), "要给出失败原因，走取消流程");
    }

    @Test
    @DisplayName("非派单环节失败不重试")
    void noRetryForOtherSteps() {

        DispatchData d = data(true, 7L);
        when(dispatchService.commit(DispatchMessage.Step.PATH, 1L, 2L, d))
                .thenReturn(Result.fail("路线失败"));

        deliver(new DispatchMessage(1L, 2L, DispatchMessage.Step.PATH, true, d, 0));

        verify(publisher, never()).publishEvent(any());
    }
}