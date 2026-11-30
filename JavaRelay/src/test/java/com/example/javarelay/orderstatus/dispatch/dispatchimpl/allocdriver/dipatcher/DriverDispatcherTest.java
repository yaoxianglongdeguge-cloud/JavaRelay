package com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.dipatcher;

import com.example.javarelay.infra.GeoUtil;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.metric.judgedriver.impl.DistanceMetric;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.metric.judgedriver.impl.IdleMetric;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.metric.judgedriver.impl.ScoreMetric;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.metric.judgepassenger.impl.DefaultPassengerMetric;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.pojo.DriverCandidate;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.pojo.DriverMatchJob;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.pojo.DriverMatchResult;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.pojo.PassengerCandidate;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.DriverMatchConstants;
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

    private final DriverDispatcher dispatcher = newDriver();
    // 引擎自己解析指标，测试里把两类指标都塞进去
    private static DriverDispatcher newDriver() {

        DriverDispatcher d = new DriverDispatcher();
        d.driverMetrics = List.of(new DistanceMetric(), new IdleMetric(), new ScoreMetric());
        d.passengerMetrics = List.of(new DefaultPassengerMetric());
        return d;
    }

    private static DriverMatchJob order(long orderId, double lng, double lat, String type) {
        DriverMatchJob job = new DriverMatchJob();
        job.setOrderId(orderId);
        job.setPassengerId(orderId);
        job.setStartLng(lng);
        job.setStartLat(lat);
        job.setType(type);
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

        List<DriverMatchJob> orders = List.of(
                order(1, 120.15, 30.28, "default"),
                order(2, 120.20, 30.30, "idle"));

        List<DriverCandidate> drivers = List.of(
                driver(101, 120.15, 30.28, 500),
                driver(102, 120.15, 30.30, 2000),
                driver(103, 121.00, 31.00, 100));

        double[][] w = dispatcher.weights(orders, drivers);

        assertEquals(2, w.length);
        assertEquals(3, w[0].length);

        // 订单1 用距离指标：同点为满分，2.2 公里中等，超出 5 公里置零
        assertEquals(1.0, w[0][0], 1e-9);
        assertTrue(w[0][1] > 0 && w[0][1] < 1);
        assertEquals(0.0, w[0][2], 1e-9);

        // 订单2 用空闲指标：司机 101 超出半径被排除层挡掉，102 空闲 2 秒
        assertEquals(0.0, w[1][0], 1e-9);
        assertEquals(2000.0 / 600_000, w[1][1], 1e-9);
        assertEquals(0.0, w[1][2], 1e-9);
    }

    @Test
    @DisplayName("empty input")
    void emptyInput() {
        assertEquals(0, dispatcher.weights(List.of(), List.of()).length);
    }


    @Test
    @DisplayName("assign publishes DRIVER done message")
    void assign() {

        DriverDispatcher task = newDriver();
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

        DriverDispatcher task = newDriver();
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

        DriverDispatcher task = newDriver();
        List<DriverMatchJob> orders = List.of(order(1, 120.15, 30.28, "default"));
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

        DriverDispatcher task = newDriver();
        DriverMatchJob mine = order(1, 120.15, 30.28, "default");
        mine.setPassengerId(1L);

        DriverMatchJob other = order(2, 120.15, 30.28, "default");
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

        DriverDispatcher task = newDriver();
        List<DriverMatchJob> orders = List.of(order(1, 120.15, 30.28, "default"));
        List<DriverCandidate> drivers = List.of(driver(101, 120.15, 30.28, 0));

        task.markAvoid(1L, 101L);

        double[][] w = task.weights(orders, drivers);
        task.applyAvoid(orders, drivers, w);

        assertEquals(1, task.noCandidateRows(w));
    }

    @Test
    @DisplayName("回避过期后可以重新派单")
    void avoidExpires() {

        DriverDispatcher task = newDriver();
        List<DriverMatchJob> orders = List.of(order(1, 120.15, 30.28, "default"));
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

        DriverDispatcher task = newDriver();
        // 订单起点与两个司机：一个在 0 米，一个约 5.5 公里
        List<DriverMatchJob> orders = List.of(order(1, 120.15, 30.28, "idle"));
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

    private static DriverCandidate withDest(long driverId, double lng, double lat,
                                           double destLng, double destLat) {

        DriverCandidate c = driver(driverId, lng, lat, 0);
        c.setHasDest(true);
        c.setDestLng(destLng);
        c.setDestLat(destLat);
        return c;
    }

    // 带完整行程的订单：顺路判定要算"接客→送达→去自己目的地"的完整路径
    private static DriverMatchJob orderWithTrip(long orderId, double startLng, double startLat,
                                                double endLng, double endLat) {

        DriverMatchJob job = order(orderId, startLng, startLat, "default");

        PassengerCandidate p = new PassengerCandidate();
        p.setOrderId(orderId);
        p.setEndLng(endLng);
        p.setEndLat(endLat);
        p.setTripKm(GeoUtil.getDistance(startLng, startLat, endLng, endLat) / 1000.0);
        job.setPassenger(p);

        return job;
    }

    // 司机在 (120.15,30.28)，目的地往东 (120.20,30.28)，无目的地时这条规则跳过
    private static DriverCandidate driverWithDest() {
        return withDest(101, 120.15, 30.28, 120.20, 30.28);
    }

    @Test
    @DisplayName("顺路：乘客起终点都在去目的地的路上")
    void onTheWayKeepsEdge() {

        DriverDispatcher task = newDriver();

        // 起 120.17 → 终 120.19，都在 120.15 → 120.20 之间
        List<DriverMatchJob> orders = List.of(orderWithTrip(1, 120.17, 30.28, 120.19, 30.28));
        List<DriverCandidate> drivers = List.of(driverWithDest());

        double[][] w = task.weights(orders, drivers);

        assertTrue(w[0][0] > 0, "顺路单应该能派出去");
    }

    @Test
    @DisplayName("不顺路：乘客起点就在反方向")
    void detourZeroesEdge() {

        DriverDispatcher task = newDriver();

        // 起 120.10（西）→ 终 120.05（更西），司机却要去 120.20
        List<DriverMatchJob> orders = List.of(orderWithTrip(1, 120.10, 30.28, 120.05, 30.28));
        List<DriverCandidate> drivers = List.of(driverWithDest());

        double[][] w = task.weights(orders, drivers);

        assertEquals(0.0, w[0][0], 1e-9, "绕路太多不该派");
    }

    @Test
    @DisplayName("不顺路：起点顺路但乘客终点反方向（只看起点会误判）")
    void passengerStartOnWayButTripOpposite() {

        DriverDispatcher task = newDriver();

        // 起 120.17 正好在司机路上，但乘客要去 120.10（反方向 6 公里）
        // 只算 A→B→D 会得到 0，算完整路径 A→B→C→D 才看得出绕了 12 公里
        List<DriverMatchJob> orders = List.of(orderWithTrip(1, 120.17, 30.28, 120.10, 30.28));
        List<DriverCandidate> drivers = List.of(driverWithDest());

        double[][] w = task.weights(orders, drivers);

        assertEquals(0.0, w[0][0], 1e-9, "乘客终点在反方向，不能算顺路");
    }

    @Test
    @DisplayName("没设目的地的司机不受顺路规则影响")
    void noDestinationSkipsRule() {

        DriverDispatcher task = newDriver();

        // 同样是反方向乘客，但司机没设目的地
        List<DriverMatchJob> orders = List.of(orderWithTrip(1, 120.10, 30.28, 120.05, 30.28));
        List<DriverCandidate> drivers = List.of(driver(101, 120.15, 30.28, 0));

        double[][] w = task.weights(orders, drivers);

        assertTrue(w[0][0] > 0, "空闲司机没有目的地，这条规则跳过");
    }

    @Test
    @DisplayName("顺路：乘客终点就在司机目的地旁边")
    void passengerNearDestination() {

        DriverDispatcher task = newDriver();

        List<DriverMatchJob> orders = List.of(orderWithTrip(1, 120.199, 30.2801, 120.201, 30.28));
        List<DriverCandidate> drivers = List.of(driverWithDest());

        double[][] w = task.weights(orders, drivers);

        assertTrue(w[0][0] > 0, "乘客终点就在目的地旁，绕路很小");
    }

    @Test
    @DisplayName("乘客数据缺失时不拦单（宁可不筛也不误杀）")
    void missingPassengerDoesNotBlock() {

        DriverDispatcher task = newDriver();

        // order() 不带 PassengerCandidate
        List<DriverMatchJob> orders = List.of(order(1, 120.10, 30.28, "default"));
        List<DriverCandidate> drivers = List.of(driverWithDest());

        double[][] w = task.weights(orders, drivers);

        assertTrue(w[0][0] > 0, "算不出完整路径就不做顺路筛选");
    }
}
