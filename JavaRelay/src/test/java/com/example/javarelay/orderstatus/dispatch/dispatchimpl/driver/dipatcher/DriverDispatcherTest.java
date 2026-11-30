package com.example.javarelay.orderstatus.dispatch.dispatchimpl.driver.dipatcher;

import com.example.javarelay.orderstatus.dispatch.dispatchimpl.driver.metric.DriverMetric;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.driver.metric.impl.DistanceMetric;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.driver.metric.impl.IdleMetric;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.driver.pojo.DriverCandidate;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.driver.pojo.DriverMatchJob;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.driver.pojo.DriverMatchResult;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.driver.DriverMatchConstants;
import com.example.javarelay.orderstatus.dispatch.mqtask.messagecells.DispatchMessage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class DriverDispatcherTest {

    private final DriverDispatcher dispatcher = new DriverDispatcher();

    private static DriverMatchJob order(long orderId, double lng, double lat, DriverMetric metric) {
        DriverMatchJob job = new DriverMatchJob();
        job.setOrderId(orderId);
        job.setPassengerId(orderId);
        job.setStartLng(lng);
        job.setStartLat(lat);
        job.setMetric(metric);
        return job;
    }

    private static DriverCandidate driver(long driverId, double lng, double lat, long idleMillis) {
        DriverCandidate c = new DriverCandidate();
        c.setDriverId(driverId);
        c.setLng(lng);
        c.setLat(lat);
        c.setIdleMillis(idleMillis);
        return c;
    }

    @Test
    @DisplayName("weight matrix")
    void weightMatrix() {

        DistanceMetric distanceMetric = new DistanceMetric();
        distanceMetric.getParams().setDistanceMaxMeters(1000);

        IdleMetric idleMetric = new IdleMetric();
        idleMetric.getParams().setIdleCapMillis(1000);

        List<DriverMatchJob> orders = List.of(
                order(1, 120.15, 30.28, distanceMetric),
                order(2, 120.20, 30.30, idleMetric));

        List<DriverCandidate> drivers = List.of(
                driver(101, 120.15, 30.28, 500),
                driver(102, 120.15, 30.30, 2000),
                driver(103, 121.00, 31.00, 100));

        double[][] w = dispatcher.weights(orders, drivers);

        assertEquals(2, w.length);
        assertEquals(3, w[0].length);

        assertEquals(1.0, w[0][0], 1e-9);
        assertEquals(0.0, w[0][1], 1e-9);
        assertEquals(0.0, w[0][2], 1e-9);

        assertEquals(0.0, w[1][0], 1e-9);   // 超出 5 公里，被排除层置零
        assertEquals(1.0, w[1][1], 1e-9);
        assertEquals(0.0, w[1][2], 1e-9);   // 超出 5 公里，被排除层置零
    }

    @Test
    @DisplayName("empty input")
    void emptyInput() {
        assertEquals(0, dispatcher.weights(List.of(), List.of()).length);
    }


    @Test
    @DisplayName("assign publishes DRIVER done message")
    void assign() {

        DriverDispatcher task = new DriverDispatcher();
        ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
        task.eventPublisher = publisher;

        DriverMatchJob job = new DriverMatchJob();
        job.setOrderId(1L);
        job.setPassengerId(2L);

        DriverCandidate driver = new DriverCandidate();
        driver.setDriverId(101L);

        DriverMatchResult result = new DriverMatchResult();
        result.setJob(job);
        result.setDriver(driver);
        result.setWeight(0.9);

        task.assign(result);

        ArgumentCaptor<DispatchMessage> captor = ArgumentCaptor.forClass(DispatchMessage.class);
        verify(publisher).publishEvent(captor.capture());

        DispatchMessage message = captor.getValue();

        assertTrue(message.getMsg().isDone());
        assertEquals(DispatchMessage.Step.DRIVER, message.getMsg().getStep());
        assertEquals(1L, message.getMsg().getOrderId());
        assertEquals(2L, message.getMsg().getPassengerId());
        assertEquals(101L, message.getMsg().getData().getDriverId());
    }

    @Test
    @DisplayName("超时的 job 不回队，改为向派单引擎报告 DRIVER 环节失败")
    void dropTimeout() {

        DriverDispatcher task = new DriverDispatcher();
        ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
        task.eventPublisher = publisher;

        long now = System.currentTimeMillis();

        DriverMatchJob fresh = new DriverMatchJob();
        fresh.setOrderId(1L);
        fresh.setEnqueueAt(now);

        DriverMatchJob expired = new DriverMatchJob();
        expired.setOrderId(2L);
        expired.setPassengerId(20L);
        expired.setEnqueueAt(now - DriverMatchConstants.MATCH_DEADLINE_MS - 1);

        List<DriverMatchJob> alive = task.dropTimeout(List.of(fresh, expired));

        assertEquals(1, alive.size());
        assertEquals(1L, alive.get(0).getOrderId());

        // 超时不再自己取消，而是发一条 DRIVER 步骤的"完成但失败"
        ArgumentCaptor<DispatchMessage> captor = ArgumentCaptor.forClass(DispatchMessage.class);
        verify(publisher).publishEvent(captor.capture());

        DispatchMessage message = captor.getValue();

        assertTrue(message.getMsg().isDone());
        assertEquals(DispatchMessage.Step.DRIVER, message.getMsg().getStep());
        assertEquals(2L, message.getMsg().getOrderId());
        assertEquals(20L, message.getMsg().getPassengerId());
        assertEquals("附近无可用司机", message.getMsg().getData().getFailReason());
    }
    // ==================== 拒单回避 ====================

    @Test
    @DisplayName("拒单后该乘客不再匹配到这个司机")
    void avoidZeroesEdge() {

        DriverDispatcher task = new DriverDispatcher();

        DistanceMetric metric = new DistanceMetric();
        metric.getParams().setDistanceMaxMeters(5000);

        List<DriverMatchJob> orders = List.of(order(1, 120.15, 30.28, metric));
        List<DriverCandidate> drivers = List.of(
                driver(101, 120.15, 30.28, 0),
                driver(102, 120.16, 30.28, 0));

        task.markAvoid(1L, 101L);

        double[][] w = task.weights(orders, drivers);
        assertEquals(1.0, w[0][0], 1e-9);   // 置零前是最高分

        int zeroed = task.applyAvoid(orders, drivers, w);

        assertEquals(1, zeroed);
        assertEquals(0.0, w[0][0], 1e-9);   // 被回避
        assertTrue(w[0][1] > 0);            // 其他司机不受影响
    }

    @Test
    @DisplayName("回避只针对该乘客，不影响同一司机接别人的单")
    void avoidIsPerPassenger() {

        DriverDispatcher task = new DriverDispatcher();

        DistanceMetric metric = new DistanceMetric();
        metric.getParams().setDistanceMaxMeters(5000);

        DriverMatchJob mine = order(1, 120.15, 30.28, metric);
        mine.setPassengerId(1L);

        DriverMatchJob other = order(2, 120.15, 30.28, metric);
        other.setPassengerId(2L);

        List<DriverCandidate> drivers = List.of(driver(101, 120.15, 30.28, 0));

        task.markAvoid(1L, 101L);

        double[][] w = task.weights(List.of(mine, other), drivers);
        task.applyAvoid(List.of(mine, other), drivers, w);

        assertEquals(0.0, w[0][0], 1e-9);   // 乘客 1 回避
        assertTrue(w[1][0] > 0);            // 乘客 2 不回避
    }

    @Test
    @DisplayName("全部候选都被回避时，该行没有任何可行候选")
    void allAvoided() {

        DriverDispatcher task = new DriverDispatcher();

        DistanceMetric metric = new DistanceMetric();
        metric.getParams().setDistanceMaxMeters(5000);

        List<DriverMatchJob> orders = List.of(order(1, 120.15, 30.28, metric));
        List<DriverCandidate> drivers = List.of(driver(101, 120.15, 30.28, 0));

        task.markAvoid(1L, 101L);

        double[][] w = task.weights(orders, drivers);
        task.applyAvoid(orders, drivers, w);

        assertEquals(1, task.noCandidateRows(w));
    }

    @Test
    @DisplayName("回避过期后可以重新派单")
    void avoidExpires() {

        DriverDispatcher task = new DriverDispatcher();

        DistanceMetric metric = new DistanceMetric();
        metric.getParams().setDistanceMaxMeters(5000);

        List<DriverMatchJob> orders = List.of(order(1, 120.15, 30.28, metric));
        List<DriverCandidate> drivers = List.of(driver(101, 120.15, 30.28, 0));

        // 负 TTL：写入即过期
        task.markAvoid(1L, 101L, -1000L);

        assertFalse(task.avoided(1L, 101L));

        double[][] w = task.weights(orders, drivers);
        assertEquals(0, task.applyAvoid(orders, drivers, w));
        assertEquals(1.0, w[0][0], 1e-9);

        // 过期的行会被清掉
        task.purgeExpired();
        assertEquals(0, task.avoidSize());
    }
    @Test
    @DisplayName("idle 指标也受候选半径约束（排除层在 score 外面）")
    void idleMetricAlsoGatedByRadius() {

        DriverDispatcher task = new DriverDispatcher();

        IdleMetric idle = new IdleMetric();
        idle.getParams().setIdleCapMillis(1000);

        // 订单起点与两个司机：一个在 0 米，一个约 5.5 公里
        List<DriverMatchJob> orders = List.of(order(1, 120.15, 30.28, idle));
        List<DriverCandidate> drivers = List.of(
                driver(101, 120.15, 30.28, 1000),
                driver(102, 120.20, 30.28, 1000));   // 约 4.8 公里，仍在半径内

        double[][] w = task.weights(orders, drivers);

        assertTrue(w[0][0] > 0);
        assertTrue(w[0][1] > 0);

        // 再把第二个司机推到 6 公里外
        drivers = List.of(
                driver(101, 120.15, 30.28, 1000),
                driver(102, 120.22, 30.28, 1000));   // 约 6.7 公里，超出半径

        w = task.weights(orders, drivers);

        assertTrue(w[0][0] > 0);
        assertEquals(0.0, w[0][1], 1e-9);
    }
}
